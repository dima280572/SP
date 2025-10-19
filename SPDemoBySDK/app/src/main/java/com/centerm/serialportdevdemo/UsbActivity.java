package com.centerm.serialportdevdemo;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbEndpoint;
import android.hardware.usb.UsbInterface;
import android.hardware.usb.UsbManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Collection;

public class UsbActivity extends AppCompatActivity {

    private static final String ACTION_USB_PERMISSION = "com.example.USB_PERMISSION";
    private UsbManager usbManager;
    private UsbDevice device;
    private UsbDeviceConnection connection;
    private TextView send;
    private TextView receive;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);


        setContentView(R.layout.activity_usb);

        initView();
        usbManager = (UsbManager) getSystemService(Context.USB_SERVICE);

        IntentFilter filter = new IntentFilter(ACTION_USB_PERMISSION);
        registerReceiver(usbReceiver, filter);

        PendingIntent permissionIntent = PendingIntent.getBroadcast(this, 0, new Intent(ACTION_USB_PERMISSION), 0);

        Log.e("linpan","size" + usbManager.getDeviceList().values().size());
        Toast.makeText(this, ""+usbManager.getDeviceList().values().size(), Toast.LENGTH_SHORT).show();
        Collection<UsbDevice> list = usbManager.getDeviceList().values();

        for (UsbDevice device : usbManager.getDeviceList().values()) {
            usbManager.requestPermission(device, permissionIntent);
        }

        boolean isHost = isUsbHostSupported(this);
        Log.e("linpan", "isHost:" + isHost);

    }

    private void initView() {
        send = findViewById(R.id.send);
        receive = findViewById(R.id.receive);

        send.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                byte[] bytes = "Hello USB".getBytes();
//                connection.bulkTransfer(endpointOut, bytes, bytes.length, 0); // Send data
            }
        });

        receive.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Example of receiving data
//                byte[] buffer = new byte[64];
//                int received = connection.bulkTransfer(endpointIn, buffer, buffer.length, 0);
//                if (received > 0) {
//                    String receivedData = new String(buffer, 0, received);
//                    Toast.makeText(UsbActivity.this, "receivedData：" + receivedData, Toast.LENGTH_SHORT).show();
//                    Log.d("USB", "Received: " + receivedData);
//                }
            }
        });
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
                            // call method to set up device communication

                            setupDeviceCommunication(device);
                        }
                    } else {
                        Log.d("USB", "permission denied for device " + device);
                    }
                }
            }
        }
    };

    public boolean isUsbHostSupported(Context context) {
        PackageManager pm = context.getPackageManager();
        // 检查是否有USB_HOST_FEATURE
        return pm.hasSystemFeature(PackageManager.FEATURE_USB_HOST);
    }
//    UsbEndpoint mEndpointIn;
//    UsbEndpoint mEndpointOut;
    private void setupDeviceCommunication(UsbDevice device) {
        Log.e("linpan", "setupDeviceCommunication");
        UsbInterface usbInterface = device.getInterface(0);
        UsbEndpoint endpointIn = usbInterface.getEndpoint(0); // Adjust according to your device
        UsbEndpoint endpointOut = usbInterface.getEndpoint(1); // Adjust according to your device
//        mEndpointIn = endpointIn;
//        mEndpointOut = endpointOut;

        connection = usbManager.openDevice(device);
        connection.claimInterface(usbInterface, true);

        // Example of sending data
        byte[] bytes = "Hello USB".getBytes();
        connection.bulkTransfer(endpointOut, bytes, bytes.length, 0); // Send data

        // Example of receiving data
        byte[] buffer = new byte[64];
        int received = connection.bulkTransfer(endpointIn, buffer, buffer.length, 0);
        if (received > 0) {
            String receivedData = new String(buffer, 0, received);
            Toast.makeText(this, "receivedData：" + receivedData, Toast.LENGTH_SHORT).show();
            Log.d("USB", "Received: " + receivedData);
        }
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(usbReceiver);
        if (connection != null) {
            connection.close();
        }
    }


}
