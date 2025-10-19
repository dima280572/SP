package com.centerm.serialportdevdemo;

import android.app.AlarmManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;

import com.centerm.serialportdevdemo.databinding.ActivityLoopSendBinding;
import com.pos.util.HexUtils;

import java.util.Arrays;

@RequiresApi(api = Build.VERSION_CODES.N)
public class LoopSendActivity extends AppCompatActivity implements AlarmManager.OnAlarmListener {

    private ActivityLoopSendBinding binding;

    private boolean isSending = false;

    private int mTimes = 0;//总次数
    private int mSuccessTimes = 0;//成功
    private int mFailedTimes = 0; //失败
    private String mData = "";
    private long mInterval = 1000;//发送间隔

    private AlarmManager am;//息屏也可以计时
    private Handler handler = new Handler();//用于计时器的参数


    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityLoopSendBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        initData();
        initAlarmManager();


    }

    private void initData() {

        mData = getIntent().getStringExtra("data");
        Log.e("linpan", "mData:" + mData);
    }

    private void initAlarmManager() {
        am = (AlarmManager) getSystemService(ALARM_SERVICE);
    }

    /**
     * 计时开始
     * 7.0以上系统可以使用的api
     */
    public void timingBeginsForSendData(long time) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            am.set(AlarmManager.RTC_WAKEUP, getTargetTime(time), "send", this, handler);
        }
    }

    private long getTargetTime(long time) {
        return System.currentTimeMillis() + time;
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


    public void start(View view) {
        if (isSending) {

            Toast.makeText(this, "Sending data, please stop first", Toast.LENGTH_SHORT).show();
            return;
        }

        isSending = true;
        mInterval = Long.parseLong(binding.edInterval.getText().toString());
        Log.e("linpan", "mInterval:" + mInterval);
        if (mData.isEmpty() || mData.length() % 2 != 0) {
            binding.tvError.setText("Error: " + "Please input a right text.");
            return;
        }
        //计时开始
        timingBeginsForSendData(mInterval);
        send();

    }

    public void stop(View view) {
        stopLoop();
    }

    private void stopLoop() {
        isSending = false;
        reset();
        if (am != null) {
            am.cancel(this);
        }
    }


    public void send() {
        if (SendDeviceManager.getInstance().getExSerialPortDevice() == null) {
            //提示异常
            binding.tvError.setText("Error: " + "SerialPortDevice is null.");
            return;
        }

        boolean result = SendDeviceManager.getInstance().getExSerialPortDevice().sendData(HexUtils.hexStringToByte(mData));


        if (result) {
            new Thread() {
                @Override
                public void run() {
                    Log.d("linpan", "run: start loop receive");
                    if (SendDeviceManager.getInstance().getExSerialPortDevice() != null) {
                        byte[] data1 = new byte[64];
                        int length = SendDeviceManager.getInstance().getExSerialPortDevice().receiveData(data1, 5000);
                        mTimes++;
                        if (length > 0) {
                            mSuccessTimes++;
                        } else {
                            mFailedTimes++;
                        }
                    }
                }
            }.start();

        } else {
            mTimes++;
            mFailedTimes++;
        }


        Log.e("linpan", "result:" + result);


        handler.post(new Runnable() {
            @Override
            public void run() {
                updateData();
            }
        });


    }

    /**
     * 计时到的时候触发
     */

    @Override
    public void onAlarm() {
        //计时开始
        timingBeginsForSendData(mInterval);
        send();

    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopLoop();
    }

}
