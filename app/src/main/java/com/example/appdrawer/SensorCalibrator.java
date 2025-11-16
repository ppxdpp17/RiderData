package com.example.appdrawer;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;

public class SensorCalibrator implements SensorEventListener {

    // Chaves para guardar os valores de bias
    public static final String BIAS_ACCEL_X = "bias_accel_x";
    public static final String BIAS_ACCEL_Y = "bias_accel_y";
    public static final String BIAS_ACCEL_Z = "bias_accel_z";
    public static final String BIAS_GYRO_X = "bias_gyro_x";
    public static final String BIAS_GYRO_Y = "bias_gyro_y";
    public static final String BIAS_GYRO_Z = "bias_gyro_z";

    private final SensorManager sensorManager;
    private final Sensor accelerometer;
    private final Sensor gyroscope;
    private final SharedPreferences prefs;
    private final CalibrationCallback callback;

    private final ArrayList<float[]> accelSamples = new ArrayList<>();
    private final ArrayList<float[]> gyroSamples = new ArrayList<>();
    private static final int NUM_SAMPLES = 500; // Número de amostras a recolher

    // Interface para notificar o Fragmento quando a calibração terminar
    public interface CalibrationCallback {
        void onCalibrationComplete();
        void onCalibrationFailed(String error);
    }

    public SensorCalibrator(Context context, CalibrationCallback callback) {
        this.callback = callback;
        this.sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        this.accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        this.gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
        this.prefs = context.getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE);
    }

    // Método público para iniciar o processo
    public void startCalibration() {
        if (accelerometer == null || gyroscope == null) {
            callback.onCalibrationFailed("Sensores não disponíveis.");
            return;
        }

        accelSamples.clear();
        gyroSamples.clear();

        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_FASTEST);
        sensorManager.registerListener(this, gyroscope, SensorManager.SENSOR_DELAY_FASTEST);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            if (accelSamples.size() < NUM_SAMPLES) {
                accelSamples.add(event.values.clone());
            }
        } else if (event.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
            if (gyroSamples.size() < NUM_SAMPLES) {
                gyroSamples.add(event.values.clone());
            }
        }

        // Quando tivermos amostras suficientes de ambos, calculamos a média
        if (accelSamples.size() == NUM_SAMPLES && gyroSamples.size() == NUM_SAMPLES) {
            sensorManager.unregisterListener(this);
            calculateAndSaveChanges();
        }
    }

    private void calculateAndSaveChanges() {
        float[] accelBias = calculateAverage(accelSamples);
        float[] gyroBias = calculateAverage(gyroSamples);

        SharedPreferences.Editor editor = prefs.edit();

        // ATENÇÃO: O acelerómetro em repouso deve ler [0, 0, 9.8].
        // O "bias" é o erro em relação a isso, mas a gravidade (eixo Z) varia.
        // Para simplificar, vamos assumir que o "bias" é apenas o desvio do zero
        // para os eixos X e Y. O Z é dominado pela gravidade.
        // O Giroscópio, no entanto, deve ser [0, 0, 0].

        editor.putFloat(BIAS_ACCEL_X, accelBias[0]);
        editor.putFloat(BIAS_ACCEL_Y, accelBias[1]);
        // Não calibramos o Z do acelerómetro desta forma simples
        editor.putFloat(BIAS_ACCEL_Z, 0.0f); // ou accelBias[2] se quisermos (menos recomendado)

        editor.putFloat(BIAS_GYRO_X, gyroBias[0]);
        editor.putFloat(BIAS_GYRO_Y, gyroBias[1]);
        editor.putFloat(BIAS_GYRO_Z, gyroBias[2]);

        editor.apply();

        // Notifica o Fragmento (na thread principal)
        new Handler(Looper.getMainLooper()).post(callback::onCalibrationComplete);
    }

    private float[] calculateAverage(ArrayList<float[]> samples) {
        float[] average = new float[3];
        for (float[] sample : samples) {
            average[0] += sample[0];
            average[1] += sample[1];
            average[2] += sample[2];
        }
        average[0] /= samples.size();
        average[1] /= samples.size();
        average[2] /= samples.size();
        return average;
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Não é necessário
    }
}
