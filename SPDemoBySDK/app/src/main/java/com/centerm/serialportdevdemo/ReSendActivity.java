package com.centerm.serialportdevdemo;

import android.app.AlarmManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import com.centerm.serialportdevdemo.databinding.ActivityReSendBinding;
import com.pos.sdk.DeviceManager;
import com.pos.sdk.DevicesFactory;
import com.pos.sdk.callback.ResultCallback;
import com.pos.sdk.exserialport.ExSerialPortDevice;
import com.pos.sdk.serialport.SerialPortParameter;
import com.pos.util.HexUtils;

import java.util.Arrays;

@RequiresApi(api = Build.VERSION_CODES.N)
public class ReSendActivity extends AppCompatActivity implements AlarmManager.OnAlarmListener {

    private ActivityReSendBinding binding;

    private boolean isSending = false;
    private boolean isReOpened = false;

    private int mRetryTimes = 0; //失败
    private String mData = "";
    private long mInterval = 1000;//发送间隔

    private AlarmManager am;//息屏也可以计时
    private Handler handler = new Handler();//用于计时器的参数
    private TextView tvInfo;
    private ExSerialPortDevice mSerialPortDevice;
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityReSendBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        tvInfo = binding.tvError;
        DevicesFactory.create(this, new ResultCallback<DeviceManager>() {
            @Override
            public void onFinish(DeviceManager deviceManager) {
                mSerialPortDevice = deviceManager.getExSerialPortDevice(2);//deviceManager.getSerialPortDevice();//deviceManager.getExSerialPortDevice(2);
                SendDeviceManager.getInstance().setExSerialPortDevice(mSerialPortDevice);
            }

            @Override
            public void onError(int i, String s) {

            }
        });

    }

    protected void showInfo(String format, Object... msgs) {
        final String msg = String.format(format, msgs);
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (tvInfo != null) {
                    tvInfo.setText(msg);
                }
            }
        });
    }

    protected void appendInfo(String format, Object... msgs) {
        final String msg = String.format(format, msgs);
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (tvInfo != null) {
                    if (tvInfo.getText().length() == 0) {
                        tvInfo.append(msg);
                    } else {
                        tvInfo.append("\n" + msg);
                        if (tvInfo.getParent() instanceof ScrollView) {
                            tvInfo.postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    ((ScrollView) tvInfo.getParent()).fullScroll(View.FOCUS_DOWN);
                                }
                            }, 200);
                        }
                    }
                }
            }
        });
    }

    public void start(View view) {
        appendInfo("start");
        isReOpened = binding.isReopend.isChecked();
        try {
            mRetryTimes = Integer.parseInt(binding.edRetryTimes.getText().toString());
        } catch (NumberFormatException e) {
            throw new RuntimeException(e);
        }
        showInfo("");
        send2();
    }
    public void stop(View view) {
        mRetryTimes = 0;
        appendInfo("stop");
    }

    public void clear(View view) {
        showInfo("");
    }


    public void open() {
//        boolean d = CmdLine.get(this).execute("setprop ct.vbus5v.enable 1");
//        appendInfo("Open success：" +d);
        if (mSerialPortDevice != null) {
            Bundle b = new Bundle();
            b.putByte(SerialPortParameter.TAG_DATA_BITS, SerialPortParameter.DATA_BITS_8);
            b.putByte(SerialPortParameter.TAG_CHECK_BITS, SerialPortParameter.CHECK_BITS_NONE);
            //mtk 多的
            b.putByte(SerialPortParameter.TAG_STOP_BITS, SerialPortParameter.STOP_BITS_1);
            b.putByte(SerialPortParameter.TAG_FLOW_CONTROL, SerialPortParameter.FLOW_CONTROL_NONE);
            boolean result = mSerialPortDevice.open(115200, b);
            if (result) {
                appendInfo("open true");
            } else {
                appendInfo("open false");
            }

        } else {
            appendInfo("Service not ready");
        }
    }


    public void send2() {
        if (mSerialPortDevice != null) {
            EditText editText = findViewById(R.id.ed_input);
            String value = editText.getText().toString();
            if (value.isEmpty() || value.length() % 2 != 0) {
                appendInfo("Please input a right text.");
                return;
            }
            boolean result = mSerialPortDevice.sendData(HexUtils.hexStringToByte(value));
            appendInfo("send:" + value);
            if (result) {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        if (mSerialPortDevice != null) {
                            byte[] data1 = new byte[64];
                            int length = mSerialPortDevice.receiveData(data1, 500);
                            if (length > 0) {
                                appendInfo("rcv:" + HexUtils.bcd2str(Arrays.copyOf(data1, length)));
                                mRetryTimes = 0;
                                appendInfo("finish");
                            } else {
                                appendInfo("receive timeout");
                                retry();
                            }
                        }
                    }
                }).start();
            }else{
                appendInfo("receive false");
                retry();
            }
        } else {
            showInfo("Service not ready");
        }
    }

    private void retry() {
        if (mRetryTimes > 0) {
            if (isReOpened) {
                close();
            }
            --mRetryTimes;
            mInterval = Long.parseLong(binding.edInterval.getText().toString());
            try {
                Thread.sleep(mInterval);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            if (isReOpened) {
                open();
            }
            send2();
        }else{
            appendInfo("retry finish");
        }
    }

    public void close() {
//        boolean d = CmdLine.get(this).execute("setprop ct.vbus5v.enable 0");
//        appendInfo("close：" +d);
        if (mSerialPortDevice != null) {
//            closeFlag = true;
            boolean s = mSerialPortDevice.close();
            if (s) {
                appendInfo("Close success");
            } else {
                appendInfo("Close fail");
            }

        } else {
            showInfo("Serial Port is closed");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mRetryTimes = 0;
    }

    @Override
    public void onAlarm() {

    }
}
