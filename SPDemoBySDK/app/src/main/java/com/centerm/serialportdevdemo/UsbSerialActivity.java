package com.centerm.serialportdevdemo;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbManager;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.hoho.android.usbserial.driver.UsbSerialDriver;
import com.hoho.android.usbserial.driver.UsbSerialPort;
import com.hoho.android.usbserial.driver.UsbSerialProber;
import com.hoho.android.usbserial.util.SerialInputOutputManager;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.Executors;


public class UsbSerialActivity extends AppCompatActivity {

    private static final String ACTION_USB_PERMISSION = "com.example.USB_PERMISSION";
    private UsbManager usbManager;
    private UsbSerialPort serialPort;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        usbManager = (UsbManager) getSystemService(Context.USB_SERVICE);

        IntentFilter filter = new IntentFilter();
        filter.addAction(ACTION_USB_PERMISSION);
        filter.addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED);
        filter.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
        registerReceiver(usbReceiver, filter);

    }

    private final BroadcastReceiver usbReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (ACTION_USB_PERMISSION.equals(action)) {
                synchronized (this) {
                    UsbDevice device = intent.getParcelableExtra(UsbManager.EXTRA_DEVICE);
                    if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                        if (device != null) {
                            openConnection(device);
                        }
                    } else {
                        Log.d("USB", "Permission denied for device " + device);
                    }
                }
            } else if (UsbManager.ACTION_USB_DEVICE_ATTACHED.equals(action)) {
                UsbDevice device = intent.getParcelableExtra(UsbManager.EXTRA_DEVICE);
                if (device != null) {
                    requestPermission(device);
                }
            } else if (UsbManager.ACTION_USB_DEVICE_DETACHED.equals(action)) {
                UsbDevice device = intent.getParcelableExtra(UsbManager.EXTRA_DEVICE);
                if (device != null && serialPort != null && serialPort.getDriver().getDevice().equals(device)) {
                    closeConnection();
                }
            }
        }
    };

    private void requestPermission(UsbDevice device) {
        PendingIntent permissionIntent = PendingIntent.getBroadcast(this, 0, new Intent(ACTION_USB_PERMISSION), 0);
        usbManager.requestPermission(device, permissionIntent);
    }

    private void openConnection(UsbDevice device) {
        UsbSerialDriver driver = UsbSerialProber.getDefaultProber().probeDevice(device);
        if (driver != null) {
            List<UsbSerialPort> ports = driver.getPorts();
            if (!ports.isEmpty()) {
                serialPort = ports.get(0);
                UsbDeviceConnection connection = usbManager.openDevice(driver.getDevice());
                if (connection != null) {
                    try {
                        serialPort.open(connection);
                        serialPort.setParameters(9600, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE);
                        SerialInputOutputManager usbIoManager = new SerialInputOutputManager(serialPort, new SerialInputOutputManager.Listener() {
                            @Override
                            public void onNewData(byte[] data) {
                                runOnUiThread(() -> {
                                    String receivedData = new String(data);
                                    Log.d("SerialData", "Received: " + receivedData);
                                });
                            }

                            @Override
                            public void onRunError(Exception e) {
                                Log.e("SerialData", "Error: ", e);
                            }
                        });
                        Executors.newSingleThreadExecutor().submit(usbIoManager);
                    } catch (IOException e) {
                        Log.e("SerialData", "Error opening connection: ", e);
                        try {
                            serialPort.close();
                        } catch (IOException e2) {
                            // Ignore.
                        }
                        serialPort = null;
                    }
                }
            }
        }
    }

    private void closeConnection() {
        try {
            if (serialPort != null) {
                serialPort.close();
            }
        } catch (IOException e) {
            Log.e("SerialData", "Error closing connection: ", e);
        } finally {
            serialPort = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(usbReceiver);
        closeConnection();
    }
}
