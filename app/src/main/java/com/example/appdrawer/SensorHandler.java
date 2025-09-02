package com.example.appdrawer;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import java.util.Locale;

public class SensorHandler implements SensorEventListener {

    //Interface de callback para enviar dados para fora
    public interface SensorDataListener {
        void onAccelerometerData(float x, float y, float z);
        void onGyroscopeData(float x, float y, float z);
        void onAhrsData(float pitch, float roll, float yaw);
    }

    private SensorManager sensorManager;
    private Sensor accelerometer, gyroscope, rotationVector;
    private FileHandler fileHandler;
    private SensorDataListener listener; //Variável para o listener

    //Construtor atualizado: já não recebe UIHandler, mas sim o listener
    public SensorHandler(Context context, FileHandler fileHandler, SensorDataListener listener) {
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        this.fileHandler = fileHandler;
        this.listener = listener;
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
            rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        }
    }

    //Métodos para registar/unregister sensores individualmente
    public void registerAccelerometer(int frequencyHz) {
        if (accelerometer != null) {
            // Converte a frequência (Hz) para o período em microssegundos
            int samplingPeriodUs = 1000000 / frequencyHz;
            sensorManager.registerListener(this, accelerometer, samplingPeriodUs);
        }
    }
    public void unregisterAccelerometer() {
        if (accelerometer != null)
            sensorManager.unregisterListener(this, accelerometer);
    }

    public void registerGyroscope(int frequencyHz) {
        if (gyroscope != null) {
            int samplingPeriodUs = 1000000 / frequencyHz;
            sensorManager.registerListener(this, gyroscope, samplingPeriodUs);
        }
    }
    public void unregisterGyroscope() {
        if (gyroscope != null)
            sensorManager.unregisterListener(this, gyroscope);
    }

    public void registerAhrs(int frequencyHz) {
        if (rotationVector != null) {
            int samplingPeriodUs = 1000000 / frequencyHz;
            sensorManager.registerListener(this, rotationVector, samplingPeriodUs);
        }
    }
    public void unregisterAhrs() {
        if (rotationVector != null)
            sensorManager.unregisterListener(this, rotationVector);
    }

    public void unregisterAll() {
        sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        //Chama os métodos do nosso listener
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0], y = event.values[1], z = event.values[2];
            if (listener != null) listener.onAccelerometerData(x, y, z); //Envia dados para o fragment

            if (fileHandler != null && fileHandler.isRecording()) {
                String line = String.format(Locale.getDefault(), "ACEL,%d,%.6f,%.6f,%.6f\n", System.currentTimeMillis(), x, y, z);
                fileHandler.writeData(line);
            }
        }
        else if (event.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
            float x = event.values[0], y = event.values[1], z = event.values[2];
            if (listener != null) listener.onGyroscopeData(x, y, z);

            if (fileHandler != null && fileHandler.isRecording()) {
                String line = String.format(Locale.getDefault(), "GYRO,%d,%.6f,%.6f,%.6f\n", System.currentTimeMillis(), x, y, z);
                fileHandler.writeData(line);
            }
        }
        else if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            float[] rotationMatrix = new float[9];
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
            float[] orientation = new float[3];
            SensorManager.getOrientation(rotationMatrix, orientation);
            float pitch = (float) Math.toDegrees(orientation[1]);
            float roll = (float) Math.toDegrees(orientation[2]);
            float yaw = (float) Math.toDegrees(orientation[0]);
            if (listener != null) listener.onAhrsData(pitch, roll, yaw);

            if (fileHandler != null && fileHandler.isRecording()) {
                String line = String.format(Locale.getDefault(), "AHRS,%d,%.6f,%.6f,%.6f\n", System.currentTimeMillis(), pitch, roll, yaw);
                fileHandler.writeData(line);
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) { }
}