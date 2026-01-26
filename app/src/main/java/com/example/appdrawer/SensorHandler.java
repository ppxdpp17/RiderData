package com.example.appdrawer;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import java.util.Locale;
import android.os.HandlerThread;
import android.os.Handler;
import android.content.SharedPreferences;
import android.os.SystemClock;

public class SensorHandler{

    //Interface de callback para enviar dados para fora
    public interface SensorDataListener {
        void onAccelerometerData(float x, float y, float z);
        void onGyroscopeData(float x, float y, float z);
        void onAhrsData(float pitch, float roll, float yaw);
    }

    private SensorDataListener listener;
    private final SensorManager sensorManager;
    private Sensor accelerometer, gyroscope, rotationVector;
    private final FileHandler fileHandler;

    //---Variáveis de Bias (Calibração)---
    private float accelBiasX, accelBiasY, accelBiasZ;
    private float gyroBiasX, gyroBiasY, gyroBiasZ;

    private long bootTimeOffset = System.currentTimeMillis() - SystemClock.elapsedRealtime();

    //Construtor
    private final SensorEventListener accelListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            //---APLICAR CALIBRAÇÃO---
            float x = event.values[0] - accelBiasX;
            float y = event.values[1] - accelBiasY;
            float z = event.values[2] - accelBiasZ;
            //--------------------------

            if (listener != null) listener.onAccelerometerData(x, y, z);

            if (fileHandler != null && fileHandler.isRecording()) {
                long unixTimestamp = (event.timestamp / 1000000L) + bootTimeOffset;
                String line = String.format(Locale.US, "ACEL,%d,%.8f,%.8f,%.8f\n", unixTimestamp, x, y, z);
                fileHandler.writeData(line);
            }
        }
        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };

    private final SensorEventListener gyroListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            //---APLICAR CALIBRAÇÃO---
            float x = event.values[0] - gyroBiasX;
            float y = event.values[1] - gyroBiasY;
            float z = event.values[2] - gyroBiasZ;
            //--------------------------

            if (listener != null) listener.onGyroscopeData(x, y, z);

            if (fileHandler != null && fileHandler.isRecording()) {
                long unixTimestamp = (event.timestamp / 1000000L) + bootTimeOffset;

                String line = String.format(Locale.US, "GYRO,%d,%.8f,%.8f,%.8f\n", unixTimestamp, x, y, z);
                fileHandler.writeData(line);
            }
        }
        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };

    private final SensorEventListener ahrsListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            //O AHRS é um sensor virtual, sendo "fundido"
            //e calibrado pelo Android, por isso não é necessário aplicar o bias manual.
            float[] rotationMatrix = new float[9];
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
            float[] orientation = new float[3];
            SensorManager.getOrientation(rotationMatrix, orientation);
            float pitch = (float) Math.toDegrees(orientation[1]);
            float roll = (float) Math.toDegrees(orientation[2]);
            float yaw = (float) Math.toDegrees(orientation[0]);
            if (listener != null) listener.onAhrsData(pitch, roll, yaw);

            if (fileHandler != null && fileHandler.isRecording()) {
                long unixTimestamp = (event.timestamp / 1000000L) + bootTimeOffset;
                String line = String.format(Locale.US, "AHRS,%d,%.8f,%.8f,%.8f\n", unixTimestamp, pitch, roll, yaw);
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
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
            rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        }

        //---CARREGAR OS VALORES DE BIAS GUARDADOS---
        SharedPreferences prefs = context.getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE);
        accelBiasX = prefs.getFloat(SensorCalibrator.BIAS_ACCEL_X, 0.0f);
        accelBiasY = prefs.getFloat(SensorCalibrator.BIAS_ACCEL_Y, 0.0f);
        accelBiasZ = prefs.getFloat(SensorCalibrator.BIAS_ACCEL_Z, 0.0f);
        gyroBiasX = prefs.getFloat(SensorCalibrator.BIAS_GYRO_X, 0.0f);
        gyroBiasY = prefs.getFloat(SensorCalibrator.BIAS_GYRO_Y, 0.0f);
        gyroBiasZ = prefs.getFloat(SensorCalibrator.BIAS_GYRO_Z, 0.0f);
    }

    //Métodos para registar/unregister sensores individualmente
    public void registerAccelerometer(int sensorDelay) {
        if (accelerometer != null) {
            sensorManager.registerListener(accelListener, accelerometer, sensorDelay);
        }
    }
    public void unregisterAccelerometer() {
        if (accelerometer != null) sensorManager.unregisterListener(accelListener);
    }

    public void registerGyroscope(int sensorDelay) {
        if (gyroscope != null) {
            sensorManager.registerListener(gyroListener, gyroscope, sensorDelay);
        }
    }
    public void unregisterGyroscope() {
        if (gyroscope != null) sensorManager.unregisterListener(gyroListener);
    }

    public void registerAhrs(int sensorDelay) {
        if (rotationVector != null) {
            sensorManager.registerListener(ahrsListener, rotationVector, sensorDelay);
        }
    }
    public void unregisterAhrs() {
        if (rotationVector != null) sensorManager.unregisterListener(ahrsListener);
    }

    public void unregisterAll() {
        //Desregistamos cada listener individualmente para garantir
        unregisterAccelerometer();
        unregisterGyroscope();
        unregisterAhrs();
    }

    public void setListener(SensorDataListener newListener) {
        this.listener = newListener;
    }
}