package com.example.appdrawer;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.hardware.SensorManager;
import android.os.Binder;
import android.os.Build; // <-- IMPORTANTE: Adicionar este import
import android.os.IBinder;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import java.io.File;

public class RecordingService extends Service {

    private final IBinder binder = new LocalBinder();
    public static final String CHANNEL_ID = "RecordingServiceChannel";

    private FileHandler fileHandler;
    private SensorHandler sensorHandler;
    private GPSHandler gpsHandler;
    private MainViewModel dataListener;

    public class LocalBinder extends Binder {
        RecordingService getService() {
            return RecordingService.this;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        fileHandler = FileHandler.getInstance(this);
        sensorHandler = new SensorHandler(this, fileHandler, null);
        gpsHandler = new GPSHandler(this, fileHandler, null);
    }

    @SuppressLint("ForegroundServiceType")
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        createNotificationChannel();
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("RiderData a Recolher Dados")
                .setContentText("A gravação está ativa em segundo plano.")
                .setSmallIcon(R.drawable.baseline_sensors_24)
                .build();

        startForeground(1, notification);

        return START_NOT_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    // --- MÉTODOS PÚBLICOS ---

    public void setDataListener(MainViewModel listener) {
        this.dataListener = listener;
        if (sensorHandler != null) sensorHandler.setListener(dataListener);
        if (gpsHandler != null) gpsHandler.setListener(dataListener);
    }

    public void startSensorAndGpsCollection() {
        sensorHandler.registerAccelerometer(SensorManager.SENSOR_DELAY_FASTEST);
        sensorHandler.registerGyroscope(SensorManager.SENSOR_DELAY_FASTEST);
        sensorHandler.registerAhrs(SensorManager.SENSOR_DELAY_FASTEST);
        gpsHandler.startLocationUpdates();
    }

    public void stopSensorAndGpsCollection() {
        sensorHandler.unregisterAll();
        gpsHandler.stopLocationUpdates();
    }

    public boolean startFileRecording(File sessionDir, String formattedMetadata) {
        try {
            fileHandler.startFileRecording(sessionDir, formattedMetadata);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public void stopFileRecording() {
        fileHandler.stopFileRecording();
    }

    public String getMetadataTemplate() {
        return fileHandler != null ? fileHandler.getMetadataTemplate() : "";
    }

    public boolean isRecording() {
        return fileHandler != null && fileHandler.isRecording();
    }

    public void toggleAccelerometer(boolean enable) {
        if (sensorHandler != null) {
            if (enable) {
                sensorHandler.registerAccelerometer(SensorManager.SENSOR_DELAY_FASTEST);
            } else {
                sensorHandler.unregisterAccelerometer();
            }
        }
    }

    public void toggleGyroscope(boolean enable) {
        if (sensorHandler != null) {
            if (enable) {
                sensorHandler.registerGyroscope(SensorManager.SENSOR_DELAY_FASTEST);
            } else {
                sensorHandler.unregisterGyroscope();
            }
        }
    }

    public void toggleAhrs(boolean enable) {
        if (sensorHandler != null) {
            if (enable) {
                sensorHandler.registerAhrs(SensorManager.SENSOR_DELAY_FASTEST);
            } else {
                sensorHandler.unregisterAhrs();
            }
        }
    }

    public void startGpsUpdates() {
        if (gpsHandler != null) {
            gpsHandler.startLocationUpdates();
        }
    }

    public void stopGpsUpdates() {
        if (gpsHandler != null) {
            gpsHandler.stopLocationUpdates();
        }
    }

    private void createNotificationChannel() {
        // CORRIGIDO: Adicionada a verificação da versão do Android
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Recording Service Channel",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(serviceChannel);
            }
        }
    }

    @Override
    public void onDestroy() {
        stopSensorAndGpsCollection();
        Toast.makeText(this, "Serviço de gravação parado.", Toast.LENGTH_SHORT).show();
        super.onDestroy();
    }
}