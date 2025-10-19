package com.centerm.serialportdevdemo;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.centerm.serialportdevdemo.databinding.ActivityMainBinding;
import com.pos.sdk.DeviceManager;
import com.pos.sdk.DevicesFactory;
import com.pos.sdk.callback.ResultCallback;
import com.pos.sdk.exserialport.ExSerialPortDevice;
import com.pos.sdk.serialport.SerialPortDevice;
import com.pos.sdk.serialport.SerialPortParameter;
import com.pos.util.HexUtils;
import java.util.Arrays;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    //SerialPortDevice mSerialPortDevice;  ExSerialPortDevice mSerialPortDevice;
    private ExSerialPortDevice mSerialPortDevice;
    private TextView tvInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        config.LogConfiguration.obtainDefault(this).configure();
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        tvInfo = binding.tvInfo;
        DevicesFactory.create(this, new ResultCallback<DeviceManager>() {
            @Override
            public void onFinish(DeviceManager deviceManager) {
                mSerialPortDevice = deviceManager.getExSerialPortDevice(2);
                SendDeviceManager.getInstance().setExSerialPortDevice(mSerialPortDevice);
            }

            @Override
            public void onError(int i, String s) {

            }
        });
        binding.btnOpen.setOnClickListener(this::open);
    }

    public void open(View v) {
        if (mSerialPortDevice != null) {
            Bundle b = new Bundle();
            b.putByte(SerialPortParameter.TAG_DATA_BITS, SerialPortParameter.DATA_BITS_8);
            b.putByte(SerialPortParameter.TAG_CHECK_BITS, SerialPortParameter.CHECK_BITS_NONE);
            //mtk
            b.putByte(SerialPortParameter.TAG_STOP_BITS, SerialPortParameter.STOP_BITS_1);
            b.putByte(SerialPortParameter.TAG_FLOW_CONTROL, SerialPortParameter.FLOW_CONTROL_NONE);
            boolean result = mSerialPortDevice.open(115200, b);
            if (result) {
                closeFlag = false;
                showInfo("Open success");
            } else {
                showInfo("Open fail");
            }

        } else {
            showInfo("Service not ready");
        }
    }

    private void mtk() {
        Bundle b = new Bundle();
        b.putByte(SerialPortParameter.TAG_DATA_BITS, SerialPortParameter.DATA_BITS_8);
        b.putByte(SerialPortParameter.TAG_CHECK_BITS, SerialPortParameter.CHECK_BITS_NONE);
        b.putByte(SerialPortParameter.TAG_STOP_BITS, SerialPortParameter.STOP_BITS_1);
        b.putByte(SerialPortParameter.TAG_FLOW_CONTROL, SerialPortParameter.FLOW_CONTROL_NONE);
    }

    public void send(View v) {
        if (mSerialPortDevice != null) {
            EditText editText = findViewById(R.id.ed_input);
            String value = editText.getText().toString();
            if (value.isEmpty() || value.length() % 2 != 0) {
                appendInfo("Please input a right text.");
                return;
            }
            if (closeFlag) {
                appendInfo("Serial Port is closed");
                return;
            }


            boolean result = mSerialPortDevice.sendData(HexUtils.hexStringToByte(value));
            if (result) {
                new Thread() {
                    @Override
                    public void run() {
                        Log.d("daizy", "run: start loop receive");
                        if (mSerialPortDevice != null) {
                            byte[] data1 = new byte[64];
                            int length = mSerialPortDevice.receiveData(data1, 500);
                            if (length > 0) {
                                appendInfo("rcv:" + HexUtils.bcd2str(Arrays.copyOf(data1, length)));
                            } else {
                                appendInfo("receive timeout");
                            }
                        }
                    }
                }.start();

            }
            appendInfo("send:" + value);

        } else {
            showInfo("Service not ready");
        }
    }

    private boolean closeFlag = false;

    public void close(View v) {

        if (mSerialPortDevice != null) {
            closeFlag = true;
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

    public void clear(View v) {
        showInfo("");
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

    public void loop(View view) {

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
//            Intent intent = new Intent(MainActivity.this, LoopSendActivity.class);
            Intent intent = new Intent(MainActivity.this, LoopSendActivity2.class);
            intent.putExtra("data", binding.edInput.getText().toString());
            startActivity(intent);
        }

    }
    public void reSend(View view) {

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            Intent intent = new Intent(MainActivity.this, ReSendActivity.class);
            intent.putExtra("data", binding.edInput.getText().toString());
            startActivity(intent);
        }

    }

    public void stopLoop(View view) {
        new Thread(() -> {
            byte[] data = new byte[64];
            int result = mSerialPortDevice.receiveData(data, 5000);
            appendInfo("Receive result = " + result);
            appendInfo(HexUtils.bcd2str(data));
        }).start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        SendDeviceManager.getInstance().release();
    }



}