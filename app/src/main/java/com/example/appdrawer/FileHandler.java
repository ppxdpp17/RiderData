package com.example.appdrawer;

import android.content.Context;
import android.os.Build;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class FileHandler {
    private static volatile FileHandler INSTANCE = null;
    private File csvFile;
    private BufferedWriter csvWriter;
    private boolean isRecording = false;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
    private final Context context;

    private final String metadataTemplate;

    //cONSTRUTOR
    private FileHandler(Context context) {
        this.context = context.getApplicationContext();

        String fabricante = Build.MANUFACTURER;
        String modelo = Build.MODEL;
        int versaoSDK = Build.VERSION.SDK_INT;
        String versaoRelease = Build.VERSION.RELEASE;
        String appName = getApplicationName();
        String currentDateTime = getFormattedDateTime();

        //A atribuição da string de metadados que estava em falta
        metadataTemplate = "********************************************************************************\n" +
                "File created by the application " + appName + " for Android.\n" +
                "Creation date: " + currentDateTime + "\n" +
                "Developed by: Pedro Duarte\n" +
                "Version 3.3 November 2025\n" +
                "The " + appName + " application stores data from various sensors available on the smartphone, namely accelerometer, gyroscope, AHRS, and GPS. In addition, it records a video from the rear camera view of the phone.\n" +
                "Smartphone used:\n" +
                "Manufacturer - " + fabricante + "\n" +
                "Model - " + modelo + "\n" +
                "SDK Version - " + versaoSDK + "\n" +
                "Android Release - " + versaoRelease + "\n" +
                "***********************************************************************************************\n" +
                "CSV columns:\n" +
                "Sensor - Indicates which sensor collected the data;\n" +
                "Timestamp - Represents the moment (in milliseconds) when the data was collected;\n" +
                "Value_X - Represents X-axis values for accelerometer and gyroscope, represents pitch for AHRS, and latitude for GPS;\n" +
                "Value_Y - Represents Y-axis values for accelerometer and gyroscope, represents roll for AHRS, and longitude for GPS;\n" +
                "Value_Z - Represents Z-axis values for accelerometer and gyroscope, represents yaw for AHRS, and speed for GPS;\n" +
                "\n" +
                "Sensor Description:\n" +
                "ACEL - Accelerometer;\n" +
                "GYRO - Gyroscope;\n" +
                "AHRS - Attitude and Heading Reference System;\n" +
                "GPS - Fused Location Provider (GNSS/Network);\n"" +
                "***********************************************************************************************\n" +
                "Frequency Sampling:\n" +
                "Accelerometer - 403Hz;\n" +
                "Gyroscope - 403Hz;\n" +
                "AHRS - 201Hz;\n" +
                "GPS - 1 Hz;\n" +
                "\n" +
                "Units of Measurement:\n" +
                "Accelerometer - specific force (linear acceleration + gravity) in m/s^2;\n" +
                "Gyroscope - angular velocity in rad/s;\n" +
                "AHRS - degrees (all parameters);\n" +
                "GPS - Decimal Degrees (Value_X and Value_Y), and km/h (Value_Z);\n" +
                "***********************************************************************************************\n" +
                "COLLECTED DATA:";
    }

    public static FileHandler getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (FileHandler.class) {
                if (INSTANCE == null) {
                    INSTANCE = new FileHandler(context);
                }
            }
        }
        return INSTANCE;
    }

    public void startFileRecording(File sessionDir, String formattedMetadata) throws IOException {
        String filename = "sensor_data_" + dateFormat.format(new Date()) + ".csv";
        csvFile = new File(sessionDir, filename);
        FileOutputStream fos = new FileOutputStream(csvFile);
        csvWriter = new BufferedWriter(new OutputStreamWriter(fos, StandardCharsets.UTF_8));
        String escapedMeta = formattedMetadata.replace("\"", "\"\"");
        csvWriter.append("\"").append(escapedMeta).append("\"\n");
        csvWriter.append("Sensor,Timestamp,Valor_X,Valor_Y,Valor_Z\n");
        isRecording = true;
    }

    public void writeData(String dataLine) {
        if (isRecording && csvWriter != null) {
            try {
                csvWriter.append(dataLine);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public void stopFileRecording() {
        if (isRecording && csvWriter != null) {
            try {
                csvWriter.flush();
                csvWriter.close();
                isRecording = false;
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public boolean isRecording() {
        return isRecording;
    }

    public String getMetadataTemplate() {
        return metadataTemplate;
    }

    private String getApplicationName() {
        return context.getApplicationInfo()
                .loadLabel(context.getPackageManager())
                .toString();
    }

    private String getFormattedDateTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss z", Locale.getDefault());
        sdf.setTimeZone(TimeZone.getDefault());
        return sdf.format(new Date());
    }
}
