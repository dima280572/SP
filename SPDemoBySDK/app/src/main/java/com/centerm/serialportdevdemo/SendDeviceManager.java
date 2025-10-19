package com.centerm.serialportdevdemo;

import com.pos.sdk.exserialport.ExSerialPortDevice;
import com.pos.sdk.serialport.SerialPortDevice;

public class SendDeviceManager {

    public SendDeviceManager() {
    }

    private volatile static SendDeviceManager sInstance;

    public static SendDeviceManager getInstance() {
        if (sInstance == null) {
            synchronized (SendDeviceManager.class) {
                if (sInstance == null) {
                    sInstance = new SendDeviceManager();
                }
            }
        }
        return sInstance;
    }

    private ExSerialPortDevice mExSerialPortDevice;
    private SerialPortDevice mSerialPortDevice;


    public void setExSerialPortDevice(ExSerialPortDevice serialPortDevice) {
        mExSerialPortDevice = serialPortDevice;
    }

    public void setSerialPortDevice(SerialPortDevice serialPortDevice) {
        mSerialPortDevice = serialPortDevice;
    }

    public ExSerialPortDevice getExSerialPortDevice() {
        return mExSerialPortDevice;
    }

    public SerialPortDevice getSerialPortDevice() {
        return mSerialPortDevice;
    }

    public void release() {
        mSerialPortDevice = null;
        mExSerialPortDevice = null;
    }


}
