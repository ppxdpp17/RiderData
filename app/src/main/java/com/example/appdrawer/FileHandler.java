package com.example.appdrawer;

import android.content.Context;
import android.os.Build;
import android.os.Environment;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

//Implementado com recurso ao padrão "Singleton" para não haver conflitos entre ficheiros,
//garantindo que a aplicação usa sempre a mesma instância de FileHandler
public class FileHandler {
    private File csvFile;
    private static volatile FileHandler INSTANCE = null;    //Variável estática para guardar a instância única
    private BufferedWriter csvWriter;
    private boolean isRecording = false;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());

    //Variável para armazenar o Context
    private Context context;

    //Campos que dependem do Context e de Build
    private String fabricante;
    private String modelo;
    private int versaoSDK;
    private String versaoRelease;
    private String appName;
    private String currentDateTime;
    private String introMetadados;

    private String metadataTemplate;


    //Construtor que recebe o Context (privado para ninguém o poder chamar de fora)
    private FileHandler(Context context) {
        this.context = context.getApplicationContext();;
        //Inicia os campos que dependem do contexto e dos dados do dispositivo
        fabricante = Build.MANUFACTURER;
        modelo = Build.MODEL;
        versaoSDK = Build.VERSION.SDK_INT;
        versaoRelease = Build.VERSION.RELEASE;
        appName = getApplicationName();
        currentDateTime = getFormattedDateTime();
        //Metadados a serem inseridos no inicio do CSV
        introMetadados = "********************************************************************************\n" +
                "Arquivo criado pela aplicação " + appName + " para Android.\n" +
                "Data de criação: " + currentDateTime + "\n" +
                "Desenvolvido por: --------\n"+
                "Versão 3.0 Setembro 2025\n"+
                "A aplicação " + appName + " guarda dados de diversos sensores presentes no smartphone, nomeadamente acelerómetro, giroscópio, " +
                "AHRS, e GPS. Para além disso, grava um vídeo da visão da câmara traseira do telemóvel.\n" +
                "Smartphone utilizado:\n" +
                "Fabricante - " + fabricante + "\n" +
                "Modelo - " + modelo + "\n" +
                "Versão SDK - " + versaoSDK + "\n" +
                "Release do Android - " + versaoRelease + "\n" +
                "***********************************************************************************************\n"+
                "Colunas do CSV:\n" +
                "Sensor - Indica qual o sensor que recolheu os dados;\n" +
                "Timestamp - Representa o momento (em milissegundos) em que os dados foram recolhidos;\n" +
                "Valor_X - Representa os valores do eixo X no caso do acelerómetro e do giroscópio, representa os valores do pitch no caso do AHRS, e representa o valor da latitude no caso do GPS;\n" +
                "Valor_Y - Representa os valores do eixo Y no caso do acelerómetro e do giroscópio, representa os valores do roll no caso do AHRS, e representa o valor da longitude no caso do GPS;\n" +
                "Valor_Z - Representa os valores do eixo Z no caso do acelerómetro e do giroscópio, representa os valores do yaw no caso do AHRS, e representa o valor da velocidade no caso do GPS;\n" +
                "\n\n" +
                "Descrição de Sensores:\n" +
                "ACEL - Acelerómetro;\n" +
                "GYRO - Giroscópio;\n" +
                "AHRS - Attitude and Heading Reference System;\n" +
                "GPS - Sistema de posicionamento global\n" +
                "***********************************************************************************************\n" +
                "Frequency Sampling:\n" +
                "Acelerómetro - 403.33 Hz;\n" +
                "Giroscópio - 403.33 Hz;\n" +
                "AHRS - 201.68 Hz;\n" +
                "GPS - 1.01 Hz;\n" +
                "\n" +
                "Unidades de Medida:\n" +
                "Acelerómetro - aceleração em m/s^2;\n" +
                "Giroscópio - velocidade angular em rad/s;\n" +
                "AHRS - graus (todos os parâmetros);\n" +
                "GPS - minutos e segundos (Valor_X e Valor_Y), e km/h (Valor_Z);\n" +
                "***********************************************************************************************\n" +
                "DADOS RECOLHIDOS:\n";
    }

    //Método público para obter a instância única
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

    //Criação do ficheiro CSV
    public void startFileRecording(File sessionDir, String formattedMetadata) throws java.io.IOException {
        String filename = "sensor_data_" + dateFormat.format(new Date()) + ".csv";
        csvFile = new File(sessionDir, filename);
        FileOutputStream fos = new FileOutputStream(csvFile);
        csvWriter = new BufferedWriter(new OutputStreamWriter(fos, StandardCharsets.UTF_8));
        String escapedMeta = formattedMetadata.replace("\"", "\"\"");
        csvWriter.append("\"").append(escapedMeta).append("\"\n");
        csvWriter.append("Sensor,Timestamp,Valor_X,Valor_Y,Valor_Z\n");
        isRecording = true;
    }


    //Escrever os dados nas linhas do CSV
    public void writeData(String dataLine) {
        if (isRecording && csvWriter != null) {
            try {
                csvWriter.append(dataLine);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    //Parar a escrita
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

    //Metodo que utiliza o Context armazenado para obter o nome da aplicação
    private String getApplicationName() {
        return context.getApplicationInfo()
                .loadLabel(context.getPackageManager())
                .toString();
    }

    //Metodo para obter a data/hora formatada com fuso horário
    private String getFormattedDateTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss z", Locale.getDefault());
        sdf.setTimeZone(TimeZone.getDefault());
        return sdf.format(new Date());
    }

    public String getMetadataTemplate() {
        return metadataTemplate;
    }
}
