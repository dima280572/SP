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

import com.centerm.serialportdevdemo.databinding.ActivityLoopSend2Binding;
import com.pos.sdk.DeviceManager;
import com.pos.sdk.DevicesFactory;
import com.pos.sdk.callback.ResultCallback;
import com.pos.sdk.exserialport.ExSerialPortDevice;
import com.pos.sdk.serialport.SerialPortParameter;
import com.pos.util.HexUtils;


import org.apache.log4j.Logger;

import java.util.Arrays;

@RequiresApi(api = Build.VERSION_CODES.N)
public class LoopSendActivity2 extends AppCompatActivity implements AlarmManager.OnAlarmListener {
    protected Logger mLogger = Logger.getLogger(this.getClass());
    private ActivityLoopSend2Binding binding;

    private boolean isSending = false;
    private boolean isReOpened = false;

    private int mTimes = 0;//总次数
    private int mSuccessTimes = 0;//成功
    private int mFailedTimes = 0; //失败
    private int mRetryTimes = 0; //失败
    private int loopTime = 0; //失败
    private String mData = "";
//    private long mInterval = 1000;//发送间隔
    private boolean isRetry = false;//发送间隔

    private AlarmManager am;//息屏也可以计时
    private Handler handler = new Handler();//用于计时器的参数
    private TextView tvInfo;
    private ExSerialPortDevice mSerialPortDevice;
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityLoopSend2Binding.inflate(getLayoutInflater());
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
        mLogger.debug(msg);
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
        mLogger.debug(msg);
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
        reset();
        isReOpened = binding.isReopend.isChecked();
        isRetry = binding.isRetry.isChecked();
        try {
            loopTime = Integer.parseInt(binding.edLoopTimes.getText().toString());
        } catch (NumberFormatException e) {
            throw new RuntimeException(e);
        }
        showInfo("");
        appendInfo("start");
        sendLoop();
    }
    public void stop(View view) {
        loopTime = 0;
        appendInfo("loop stop");
    }

    public void clear(View view) {
        showInfo("");
        reset();
        updateData();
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


    public void sendLoop() {
        if (mSerialPortDevice != null) {
            EditText editText = findViewById(R.id.ed_input);
            String value = editText.getText().toString();
            if (value.isEmpty() || value.length() % 2 != 0) {
                appendInfo("Please input a right text.");
                return;
            }
            boolean result = mSerialPortDevice.sendData(HexUtils.hexStringToByte(value));
            appendInfo("send loop:" + value);
            if (result) {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        if (mSerialPortDevice != null) {
                            byte[] data1 = new byte[64];
                            int length = mSerialPortDevice.receiveData(data1, 500);
                            mTimes++;
                            if (length > 0 && length <= 35) {
                                appendInfo("send loop error rcv:" + HexUtils.bcd2str(Arrays.copyOf(data1, length)));
                                if (isRetry) {
                                    mRetryTimes = Integer.parseInt(binding.edRetryTimes.getText().toString());
                                    doRetry();
                                } else {
                                    mFailedTimes++;
                                    doLoop();
                                }
                            } else if (length > 35) {
                                appendInfo("send loop rcv:" + HexUtils.bcd2str(Arrays.copyOf(data1, length)));
                                mSuccessTimes++;
                                doLoop();
                            } else {
                                if (isRetry) {
                                    mRetryTimes = Integer.parseInt(binding.edRetryTimes.getText().toString());
                                    doRetry();
                                } else {
                                    appendInfo("send loop receive timeout");
                                    mFailedTimes++;
                                    doLoop();
                                }
                            }
                        }
                    }
                }).start();
            }else{
                appendInfo("send loop receive false");
                if (isRetry) {
                    mRetryTimes = Integer.parseInt(binding.edRetryTimes.getText().toString());
                    doRetry();
                }else{
                    mTimes++;
                    mFailedTimes++;
                    doLoop();
                }
            }
            handler.post(new Runnable() {
                @Override
                public void run() {
                    updateData();
                }
            });
        } else {
            showInfo("Service not ready");
        }
    }

    public void sendRetry() {
        if (mSerialPortDevice != null) {
            EditText editText = findViewById(R.id.ed_input);
            String value = editText.getText().toString();
            if (value.isEmpty() || value.length() % 2 != 0) {
                appendInfo("Please input a right text.");
                return;
            }
            boolean result = mSerialPortDevice.sendData(HexUtils.hexStringToByte(value));
            appendInfo("    **retry send**:" + value);
            if (result) {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        if (mSerialPortDevice != null) {
                            byte[] data1 = new byte[64];
                            int length = mSerialPortDevice.receiveData(data1, 500);
                            if (length > 0 && length <= 35) {
                                appendInfo("    **retry error rcv:" + HexUtils.bcd2str(Arrays.copyOf(data1, length)));
                                doRetry();
                            }else if (length > 35) {
                                appendInfo("    **retry rcv:" + HexUtils.bcd2str(Arrays.copyOf(data1, length)));
                                mSuccessTimes++;
                                mRetryTimes = 0;
                                doLoop();
                            } else {
                                appendInfo("    **retry receive timeout");
                                doRetry();
                            }
                        }
                    }
                }).start();
            }else{
                appendInfo("    **retry receive false");
                doRetry();
            }
            handler.post(new Runnable() {
                @Override
                public void run() {
                    updateData();
                }
            });
        } else {
            showInfo("Service not ready");
        }
    }

    private void doLoop() {
        if (loopTime > 0) {
            if (isReOpened) {
                close();
            }
            --loopTime;
            //modify by yesd 尧亮说只有进入重试机制的时候间隔
            long mLoopInterval = Long.parseLong(binding.edLoopInterval.getText().toString());
            try {
                Thread.sleep(mLoopInterval);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            if (isReOpened) {
                open();
            }
            sendLoop();
        }else{
            appendInfo("loop finish");
        }
    }
    private void doRetry() {
        if (mRetryTimes > 0) {
            if (isReOpened) {
                close();
            }
            --mRetryTimes;
           long mInterval = Long.parseLong(binding.edInterval.getText().toString());
            try {
                Thread.sleep(mInterval);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            if (isReOpened) {
                open();
            }
            sendRetry();
        }else{
            mFailedTimes++;
            appendInfo("    **try fail,failTimes add one");
            doLoop();
            handler.post(new Runnable() {
                @Override
                public void run() {
                    updateData();
                }
            });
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

    private void reset() {
        mTimes = 0;
        mSuccessTimes = 0;
        mFailedTimes = 0;
    }

    public void updateData() {
        binding.tvTimes.setText("Times: " + mTimes);
        binding.tvSuccess.setText("Success Times: " + mSuccessTimes);
        binding.tvFailed.setText("Failed Times: " + mFailedTimes);
    }
}
