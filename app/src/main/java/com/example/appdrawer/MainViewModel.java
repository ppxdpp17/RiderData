package com.example.appdrawer;

import android.app.Application;
import android.hardware.SensorManager;
import android.location.Location;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.Environment;
import androidx.annotation.NonNull;
import androidx.camera.view.PreviewView;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.camera.view.PreviewView;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import java.io.File;

public class MainViewModel extends AndroidViewModel implements GPSHandler.GPSDataListener, SensorHandler.SensorDataListener {

    private GPSHandler gpsHandler;
    private final FileHandler fileHandler;
    private VideoHandler videoHandler;
    private final SensorHandler sensorHandler;

    //LiveData para o estado da gravação. O MapFragment vai observar isto.
    private final MutableLiveData<Boolean> _isRecording = new MutableLiveData<>(false);
    public final LiveData<Boolean> isRecording = _isRecording;


    //LiveData para os dados dos sensores
    private final MutableLiveData<Location> _locationData = new MutableLiveData<>();
    public final LiveData<Location> locationData = _locationData;
    private final MutableLiveData<float[]> _accelData = new MutableLiveData<>();
    public final LiveData<float[]> accelData = _accelData;
    private final MutableLiveData<float[]> _gyroData = new MutableLiveData<>();
    public final LiveData<float[]> gyroData = _gyroData;
    private final MutableLiveData<float[]> _ahrsData = new MutableLiveData<>();
    public final LiveData<float[]> ahrsData = _ahrsData;

    // LiveData para eventos
    private final MutableLiveData<String> _navigateToDataFragment = new MutableLiveData<>(null);
    public final LiveData<String> navigateToDataFragment = _navigateToDataFragment;
    private final MutableLiveData<String> _toastMessage = new MutableLiveData<>(null);
    public final LiveData<String> toastMessage = _toastMessage;

    private File currentSessionDir;

    //Variáveis para controlar o upload para o servidor
    private final MutableLiveData<Boolean> _isUploading = new MutableLiveData<>(false);
    public final LiveData<Boolean> isUploading = _isUploading;

    private final MutableLiveData<Boolean> _uploadFinished = new MutableLiveData<>(false);
    public final LiveData<Boolean> uploadFinished = _uploadFinished;

    public MainViewModel(@NonNull Application application) {
        super(application);
        fileHandler = FileHandler.getInstance(application);
        gpsHandler = new GPSHandler(application, fileHandler, this);
        sensorHandler = new SensorHandler(application, fileHandler, this);
    }

    public void toggleAccelerometer(boolean enable) {
        SharedPreferences.Editor editor = getApplication().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE).edit();
        editor.putBoolean("sensor_accel_enabled", enable).apply();
        if (enable) {
            int freq = getFrequency(SettingsFragment.KEY_ACCEL_FREQ);
            sensorHandler.registerAccelerometer(freq);
        } else {
            sensorHandler.unregisterAccelerometer();
        }
    }

    public void toggleGyroscope(boolean enable) {
        SharedPreferences.Editor editor = getApplication().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE).edit();
        editor.putBoolean("sensor_gyro_enabled", enable).apply();
        if (enable) {
            int freq = getFrequency(SettingsFragment.KEY_GYRO_FREQ);
            sensorHandler.registerGyroscope(freq);
        } else {
            sensorHandler.unregisterGyroscope();
        }
    }

    public void toggleAhrs(boolean enable) {
        SharedPreferences.Editor editor = getApplication().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE).edit();
        editor.putBoolean("sensor_ahrs_enabled", enable).apply();
        if (enable) {
            int freq = getFrequency(SettingsFragment.KEY_AHRS_FREQ);
            sensorHandler.registerAhrs(freq);
        } else {
            sensorHandler.unregisterAhrs();
        }
    }

    //Método para dar ao ViewModel o que ele precisa para o vídeo
    public void setupVideoHandler(LifecycleOwner owner, PreviewView previewView) {
        this.videoHandler = new VideoHandler(getApplication(), owner, previewView);
    }

    public void startRecording() {
        currentSessionDir = createSessionDirectory();
        if (currentSessionDir != null) {
            try {
                fileHandler.startFileRecording(currentSessionDir);
                if (videoHandler != null) videoHandler.startVideoRecording(currentSessionDir);
                _isRecording.setValue(true); //Atualiza o LiveData, que atualiza o botão
            } catch (Exception e) {
                _toastMessage.setValue("Erro ao iniciar gravação");
            }
        }
    }

    public void stopRecording() {
        fileHandler.stopFileRecording();
        if (videoHandler != null) {
            videoHandler.stopVideoRecording();
        }
        _isRecording.setValue(false);

        // CRIA UM ATRASO de 1 segundo (1000ms) antes de executar o código seguinte.
        // Isto dá tempo para os ficheiros serem finalizados no disco.
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            handleRecordingFinished();
        }, 1000); // 1 segundo de atraso
    }

    // Este novo método contém a lógica que será executada APÓS o atraso
    private void handleRecordingFinished() {
        if (currentSessionDir != null) {
            SharedPreferences prefs = getApplication().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE);
            boolean isAutoSend = prefs.getBoolean(SettingsFragment.KEY_AUTO_SEND, false);

            if (isAutoSend) {
                uploadSessionFiles(currentSessionDir, true, true);
            } else {
                // Se o envio não for automático, navega para o ecrã de dados
                _navigateToDataFragment.setValue(currentSessionDir.getAbsolutePath());
            }
        }
    }

    public void uploadSessionFiles(File sessionDir, boolean sendCsv, boolean sendVideo) {
        _isUploading.setValue(true);

        List<MultipartBody.Part> filesToUpload = new ArrayList<>();

        for (File file : sessionDir.listFiles()) {
            boolean shouldSend = (file.getName().endsWith(".mp4") && sendVideo) ||
                    (file.getName().endsWith(".csv") && sendCsv);

            if (shouldSend) {
                RequestBody requestFile = RequestBody.create(MediaType.parse("application/octet-stream"), file);
                MultipartBody.Part body = MultipartBody.Part.createFormData("files", file.getName(), requestFile);
                filesToUpload.add(body);
            }
        }

        if (filesToUpload.isEmpty()) {
            _toastMessage.setValue("Nenhum ficheiro selecionado para envio.");
            return;
        }

        ApiService apiService = RetrofitClient.getApiService();
        Call<ResponseBody> call = apiService.uploadFiles(filesToUpload);

        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    _toastMessage.setValue("Ficheiros enviados com sucesso!");

                    SharedPreferences prefs = getApplication().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE);
                    boolean isLocalSavingEnabled = prefs.getBoolean(SettingsFragment.KEY_LOCAL_STORAGE, true);
                    if (!isLocalSavingEnabled) {
                        deleteDirectory(sessionDir);
                    }
                    _uploadFinished.setValue(true);
                } else {
                    _toastMessage.setValue("Erro no servidor: " + response.message());
                }
                _isUploading.setValue(false);
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                _toastMessage.setValue("Falha na ligação: " + t.getMessage());
                _isUploading.setValue(false);
            }
        });
    }

    //Método para ser chamado quando a navegação para o DataFragment é concluída
    public void onDataFragmentNavigationComplete() {
        _navigateToDataFragment.setValue(null);
    }

    //Método para ser chamado depois de uma mensagem ser mostrada
    public void onToastMessageShown() {
        _toastMessage.setValue(null);
    }

    //Métodos auxiliares
    private File createSessionDirectory() {
        File root = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "RiderData");
        if (!root.exists() && !root.mkdirs()) return null;
        String ts = new SimpleDateFormat("dd_MM_yyyy_HH_mm_ss", Locale.getDefault()).format(new Date());
        File sessionDir = new File(root, "Collection_" + ts);
        return sessionDir.mkdirs() ? sessionDir : null;
    }

    private void deleteDirectory(File dir) {
        if (dir != null && dir.isDirectory()) {
            for (File child : dir.listFiles()) {
                deleteDirectory(child);
            }
        }
        if (dir != null) dir.delete();
    }

    public void onUploadNavigationComplete() {
        _uploadFinished.setValue(false); // Reseta o evento
    }

    public LiveData<Location> getLocationData() {
        return locationData;
    }

    public void startGpsUpdates() {
        gpsHandler.startLocationUpdates();
    }

    public void stopGpsUpdates() {
        gpsHandler.stopLocationUpdates();
    }

    @Override
    public void onLocationUpdate(Location location) {
        _locationData.postValue(location);
    }

    @Override
    public void onAccelerometerData(float x, float y, float z) {
        _accelData.postValue(new float[]{x, y, z});
    }

    @Override
    public void onGyroscopeData(float x, float y, float z) {
        _gyroData.postValue(new float[]{x, y, z});
    }

    @Override
    public void onAhrsData(float pitch, float roll, float yaw) {
        _ahrsData.postValue(new float[]{pitch, roll, yaw});
    }

    //Método Auxiliar
    private int getFrequency(String key) {
        SharedPreferences prefs = getApplication().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE);
        return (int) prefs.getFloat(key, SensorManager.SENSOR_DELAY_GAME);
    }
}