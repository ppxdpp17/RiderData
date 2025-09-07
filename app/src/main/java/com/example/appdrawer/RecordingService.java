package com.example.appdrawer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

// O ViewModel irá comunicar com este serviço para obter os dados
public class RecordingService extends Service {

    private final IBinder binder = new LocalBinder();
    public static final String CHANNEL_ID = "RecordingServiceChannel";

    // Os Handlers e o estado da gravação agora vivem aqui
    private FileHandler fileHandler;
    private SensorHandler sensorHandler;
    private GPSHandler gpsHandler;
    // O MainViewModel será o listener para os dados
    private MainViewModel dataListener;

    public class LocalBinder extends Binder {
        RecordingService getService() {
            return RecordingService.this;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        // Inicializa os handlers quando o serviço é criado
        fileHandler = FileHandler.getInstance(this);
        // O listener será definido mais tarde pelo ViewModel
        sensorHandler = new SensorHandler(this, fileHandler, null);
        gpsHandler = new GPSHandler(this, fileHandler, null);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Cria a notificação obrigatória para um Foreground Service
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

    // --- MÉTODOS PÚBLICOS PARA O VIEWMODEL CHAMAR ---

    public void setDataListener(MainViewModel listener) {
        this.dataListener = listener;
        // Agora que temos o listener, podemos passá-lo aos handlers
        sensorHandler.setListener(dataListener);
        gpsHandler.setListener(dataListener);
    }

    public void startSensorAndGpsCollection() {
        // A lógica de ler as preferências e ligar os sensores poderia vir para aqui
        // Por agora, vamos assumir que estão todos ligados com a máxima frequência
        sensorHandler.registerAccelerometer(SensorManager.SENSOR_DELAY_FASTEST);
        sensorHandler.registerGyroscope(SensorManager.SENSOR_DELAY_FASTEST);
        sensorHandler.registerAhrs(SensorManager.SENSOR_DELAY_FASTEST);
        gpsHandler.startLocationUpdates();
    }

    public void stopSensorAndGpsCollection() {
        sensorHandler.unregisterAll();
        gpsHandler.stopLocationUpdates();
    }

    // O início/fim da escrita no ficheiro é controlado a partir daqui
    public boolean startFileRecording(File sessionDir) {
        try {
            fileHandler.startFileRecording(sessionDir);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public void stopFileRecording() {
        fileHandler.stopFileRecording();
    }

    public boolean isRecording() {
        return fileHandler.isRecording();
    }

    private void createNotificationChannel() {
        NotificationChannel serviceChannel = new NotificationChannel(
                CHANNEL_ID,
                "Recording Service Channel",
                NotificationManager.IMPORTANCE_DEFAULT
        );
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(serviceChannel);
    }

    @Override
    public void onDestroy() {
        stopSensorAndGpsCollection();
        Toast.makeText(this, "Serviço de gravação parado.", Toast.LENGTH_SHORT).show();
        super.onDestroy();
    }
}