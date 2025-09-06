package com.example.appdrawer;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import java.util.Locale;
import android.os.HandlerThread;
import android.os.Handler;

public class SensorHandler{

    //Interface de callback para enviar dados para fora
    public interface SensorDataListener {
        void onAccelerometerData(float x, float y, float z);
        void onGyroscopeData(float x, float y, float z);
        void onAhrsData(float pitch, float roll, float yaw);
    }

    private final SensorManager sensorManager;
    private Sensor accelerometer, gyroscope, rotationVector;
    private final FileHandler fileHandler;
    private final SensorDataListener listener;

    private final HandlerThread sensorThread;
    private final Handler sensorHandler;


    //Construtor atualizado: já não recebe UIHandler, mas sim o listener
    private final SensorEventListener accelListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            float x = event.values[0], y = event.values[1], z = event.values[2];
            if (listener != null) listener.onAccelerometerData(x, y, z);

            if (fileHandler != null && fileHandler.isRecording()) {
                String line = String.format(Locale.US, "ACEL,%d,%.8f,%.8f,%.8f\n", System.currentTimeMillis(), x, y, z);
                fileHandler.writeData(line);
            }
        }
        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };

    private final SensorEventListener gyroListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            float x = event.values[0], y = event.values[1], z = event.values[2];
            if (listener != null) listener.onGyroscopeData(x, y, z);

            if (fileHandler != null && fileHandler.isRecording()) {
                String line = String.format(Locale.US, "GYRO,%d,%.8f,%.8f,%.8f\n", System.currentTimeMillis(), x, y, z);
                fileHandler.writeData(line);
            }
        }
        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };

    private final SensorEventListener ahrsListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            float[] rotationMatrix = new float[9];
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
            float[] orientation = new float[3];
            SensorManager.getOrientation(rotationMatrix, orientation);
            float pitch = (float) Math.toDegrees(orientation[1]);
            float roll = (float) Math.toDegrees(orientation[2]);
            float yaw = (float) Math.toDegrees(orientation[0]);
            if (listener != null) listener.onAhrsData(pitch, roll, yaw);

            if (fileHandler != null && fileHandler.isRecording()) {
                String line = String.format(Locale.US, "AHRS,%d,%.8f,%.8f,%.8f\n", System.currentTimeMillis(), pitch, roll, yaw);
                fileHandler.writeData(line);
            }
        }
        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };

    public SensorHandler(Context context, FileHandler fileHandler, SensorDataListener listener) {
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        this.fileHandler = fileHandler;
        this.listener = listener;

        sensorThread = new HandlerThread("SensorThread", Thread.NORM_PRIORITY);
        sensorThread.start();
        // O Handler vai usar a thread que acabámos de criar
        this.sensorHandler = new Handler(sensorThread.getLooper());

        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
            rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        }
    }

    //Métodos para registar/unregister sensores individualmente
    public void registerAccelerometer(int sensorDelay) {
        if (accelerometer != null) {
            sensorManager.registerListener(accelListener, accelerometer, sensorDelay, this.sensorHandler);
        }
    }
    public void unregisterAccelerometer() {
        if (accelerometer != null) sensorManager.unregisterListener(accelListener);
    }

    public void registerGyroscope(int sensorDelay) {
        if (gyroscope != null) {
            sensorManager.registerListener(gyroListener, gyroscope, sensorDelay, this.sensorHandler);
        }
    }
    public void unregisterGyroscope() {
        if (gyroscope != null) sensorManager.unregisterListener(gyroListener);
    }

    public void registerAhrs(int sensorDelay) {
        if (rotationVector != null) {
            sensorManager.registerListener(ahrsListener, rotationVector, sensorDelay, this.sensorHandler);
        }
    }
    public void unregisterAhrs() {
        if (rotationVector != null) sensorManager.unregisterListener(ahrsListener);
    }

    public void quit() {
        if (sensorThread != null) {
            sensorThread.quitSafely();
        }
    }

    public void unregisterAll() {
        // Desregistamos cada listener individualmente para garantir
        unregisterAccelerometer();
        unregisterGyroscope();
        unregisterAhrs();
    }
}