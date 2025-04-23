package com.example.appdrawer;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import java.util.Locale;

public class SensorHandler implements SensorEventListener {
    private SensorManager sensorManager;
    private Sensor accelerometer, gyroscope, rotationVector;
    private UIHandler uiHandler;
    private FileHandler fileHandler;

    //Ligação com outros Handlers e os diversos sensores
    public SensorHandler(Context context, UIHandler uiHandler, FileHandler fileHandler) {
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        this.uiHandler = uiHandler;
        this.fileHandler = fileHandler;
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
            rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        }
    }

    //Registar os sensores com o máximo de frequência possível
    public void registerSensors() {
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_FASTEST);
        sensorManager.registerListener(this, gyroscope, SensorManager.SENSOR_DELAY_FASTEST);
        sensorManager.registerListener(this, rotationVector, SensorManager.SENSOR_DELAY_FASTEST);
    }

    //"Desconectar" sensores
    public void unregisterSensors() {
        sensorManager.unregisterListener(this);
    }

    //Atualizar dados dos sensores continuamente
    @Override
    public void onSensorChanged(SensorEvent event) {
        //Dados do acelerómetro
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0], y = event.values[1], z = event.values[2];
            uiHandler.updateAccelerometer(x, y, z);

            if (fileHandler.isRecording()) {
                long time = System.currentTimeMillis();
                String line = String.format(Locale.getDefault(), "ACEL," + time + "," + x + "," + y + "," + z + "\n");
                fileHandler.writeData(line);
            }
        }
        //Dados do giroscópio
        else if (event.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
            float x = event.values[0], y = event.values[1], z = event.values[2];
            uiHandler.updateGyroscope(x, y, z);
            if (fileHandler.isRecording()) {
                long time = System.currentTimeMillis();
                String line = String.format(Locale.getDefault(), "GYRO," + time + "," + x + "," + y + "," + z + "\n");
                fileHandler.writeData(line);
            }
        }
        //Dados do AHRS
        else if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            float[] rotationMatrix = new float[9];
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
            float[] orientation = new float[3];
            SensorManager.getOrientation(rotationMatrix, orientation);
            float pitch = (float) Math.toDegrees(orientation[1]);
            float roll = (float) Math.toDegrees(orientation[2]);
            float yaw = (float) Math.toDegrees(orientation[0]);
            uiHandler.updateAHRS(pitch, roll, yaw);
            if (fileHandler.isRecording()) {
                long time = System.currentTimeMillis();
                String line = String.format(Locale.getDefault(), "AHRS," + time + "," + pitch + "," + roll + "," + yaw + "\n");
                fileHandler.writeData(line);
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
