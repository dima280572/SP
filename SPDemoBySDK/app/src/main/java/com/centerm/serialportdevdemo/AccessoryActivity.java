package com.centerm.serialportdevdemo;

import android.content.Context;
import android.hardware.usb.UsbAccessory;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbManager;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Arrays;

public class AccessoryActivity extends AppCompatActivity {
    private UsbManager usbManager;
    private UsbAccessory accessory;
    private UsbDeviceConnection connection;
    private boolean enableThread = false;
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_usb);

        usbManager = (UsbManager) getSystemService(Context.USB_SERVICE);

        if (getIntent().getAction().equals(UsbManager.ACTION_USB_ACCESSORY_ATTACHED)) {
            Toast.makeText(this, "SSSS", Toast.LENGTH_SHORT).show();
            accessory = getIntent().getParcelableExtra(UsbManager.EXTRA_ACCESSORY);
            if (accessory != null) {
                Toast.makeText(this, "SSSSDDD", Toast.LENGTH_SHORT).show();
                setupAccessory(accessory);
            }
        }

    }


    private void setupAccessory(UsbAccessory accessory) {
        // Open and set up communication with the host
        Log.d("USB", "Accessory connected: " + accessory);
        Toast.makeText(this, "SSSSDDDsss", Toast.LENGTH_SHORT).show();
        ParcelFileDescriptor fileDescriptor =  usbManager.openAccessory(accessory);
        FileDescriptor fd = fileDescriptor.getFileDescriptor();
        FileInputStream inputStream = new FileInputStream(fd);
        FileOutputStream outputStream = new FileOutputStream(fd);
        enableThread = true;
        new AccessoryReadThread(inputStream).start();
        new AccessoryWriteThread(outputStream).start();
    }

    /**
     * Background thread that continuously reads from the
     * connected usb accessory
     */
    private class AccessoryReadThread extends Thread
    {
        private static final String TAG = "AccessoryReadThread";
        private FileInputStream inStream;

        public AccessoryReadThread(FileInputStream stream) { this.inStream = stream; }

        @Override
        public void run()
        {
            Log.d(TAG, "AccessoryThread Running");

            byte[] buffer = new byte[1024];

            while (enableThread)
            {
                try
                {
                    if (inStream!= null)
                    {
                        int read = inStream.read(buffer, 0, 1024);

                        Log.i(TAG, "run: "+ read + new String(buffer));
                    }
                }
                catch (IOException e)
                {
                    e.printStackTrace();
                }
            }
        }
    }

    /*
     * Background thread that continuously sends messages stored in the queue to the
     * connected usb accessory
     */
    private class AccessoryWriteThread extends Thread {
        private static final String TAG = "AccessoryWriteThread";
        private FileOutputStream outStream;

        public AccessoryWriteThread(FileOutputStream outputStream) {
            this.outStream = outputStream;
        }

        public void run() {
            while (enableThread) {
                try {
                    if (outStream != null) {
                        byte[] data = "byebye".getBytes();
                        sendPacket(data, 0, data.length);
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }

        private void sendPacket(byte[] buffer, int offset, int length) {
            try {
                if (outStream != null) {
                    outStream.write(buffer, offset, length);
                    Log.d(TAG, "Sent: " + new String(buffer));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

}
