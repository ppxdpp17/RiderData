package com.example.appdrawer;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.SensorManager;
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
import androidx.camera.view.PreviewView;
import java.lang.ref.WeakReference;


public class MainViewModel extends AndroidViewModel implements GPSHandler.GPSDataListener, SensorHandler.SensorDataListener {

    private RecordingService recordingService;

    // LiveData para o estado da gravação
    private final MutableLiveData<Boolean> _isRecording = new MutableLiveData<>(false);
    public final LiveData<Boolean> isRecording = _isRecording;

    // LiveData para os dados dos sensores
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

    // LiveData para o estado do upload
    private final MutableLiveData<Boolean> _isUploading = new MutableLiveData<>(false);
    public final LiveData<Boolean> isUploading = _isUploading;
    private final MutableLiveData<Boolean> _uploadFinished = new MutableLiveData<>(false);
    public final LiveData<Boolean> uploadFinished = _uploadFinished;

    private File currentSessionDir;

    // Variáveis para calcular a frequência real
    private long accelSampleCount, gyroSampleCount, ahrsSampleCount, gpsSampleCount;
    private long accelStartTime, gyroStartTime, ahrsStartTime, gpsStartTime;
    private long accelEndTime, gyroEndTime, ahrsEndTime, gpsEndTime;

    FileHandler fileHandler;

    private final MutableLiveData<Boolean> _isServiceReady = new MutableLiveData<>(false);
    public final LiveData<Boolean> isServiceReady = _isServiceReady;


    private WeakReference<PreviewView> pendingPreviewRef = null;

    public MainViewModel(@NonNull Application application) {
        super(application);
    }


    public void toggleAccelerometer(boolean enable) {
        if (recordingService != null) {
            // Guarda a preferência e DELEGA a ação para o serviço
            SharedPreferences.Editor editor = getApplication().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE).edit();
            editor.putBoolean("sensor_accel_enabled", enable).apply();
            recordingService.toggleAccelerometer(enable);
        }
    }

    public void toggleGyroscope(boolean enable) {
        if (recordingService != null) {
            SharedPreferences.Editor editor = getApplication().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE).edit();
            editor.putBoolean("sensor_gyro_enabled", enable).apply();
            recordingService.toggleGyroscope(enable);
        }
    }

    public void toggleAhrs(boolean enable) {
        if (recordingService != null) {
            SharedPreferences.Editor editor = getApplication().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE).edit();
            editor.putBoolean("sensor_ahrs_enabled", enable).apply();
            recordingService.toggleAhrs(enable);
        }
    }


    //Método para dar ao ViewModel o que ele precisa para o vídeo
    public void attachPreview(PreviewView previewView) {
        pendingPreviewRef = new WeakReference<>(previewView);
        if (recordingService != null) {
            recordingService.attachPreview(previewView);
        }
    }

    public void detachPreview() {
        if (pendingPreviewRef != null) pendingPreviewRef.clear();
        if (recordingService != null) {
            recordingService.detachPreview();
        }
    }

    // Em MainViewModel.java
    public void startRecording() {
        if (recordingService == null) return;

        // NOVO: se o serviço já está a gravar, não tentamos iniciar outra vez
        if (recordingService.isRecording()) {
            _toastMessage.setValue("Uma gravação já está em curso.");
            _isRecording.setValue(true); // garante consistência da UI
            return;
        }

        currentSessionDir = createSessionDirectory();
        if (currentSessionDir != null) {
            try {
                // ... resto do teu código existente para iniciar ...
                String metadataTemplate = recordingService.getMetadataTemplate();
                String initialMetadata = String.format(metadataTemplate, "calculating...", "calculating...", "calculating...", "calculating...");
                recordingService.startRecording(currentSessionDir, initialMetadata);
                _isRecording.setValue(true);
                _toastMessage.setValue("Gravação iniciada");
            } catch (Exception e) {
                _toastMessage.setValue("Erro ao iniciar gravação: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }


    public void setRecordingService(RecordingService service) {
        this.recordingService = service;
        this.recordingService.setDataListener(this);
        initializeSensorsFromPreferences();
        _isServiceReady.setValue(true);

        // **IMPORTANTE**: sincronizar o estado actual da gravação
        boolean serviceRecording = recordingService.isRecording();
        _isRecording.setValue(serviceRecording);

        // Se o serviço estiver a gravar, recupera o sessionDir (para poder parar / navegar)
        File svcDir = recordingService.getCurrentSessionDir();
        if (svcDir != null) {
            currentSessionDir = svcDir;
        }

        // se houver preview pendente, anexa-a ao service agora
        if (pendingPreviewRef != null) {
            PreviewView pv = pendingPreviewRef.get();
            if (pv != null) {
                recordingService.attachPreview(pv);
            }
        }
    }


    public void stopRecording() {
        if (recordingService == null) return;

        recordingService.stopRecording(); // Chama o método unificado de stop

        _isRecording.setValue(false);
        new Handler(Looper.getMainLooper()).postDelayed(this::handleRecordingFinished, 1000);
    }

    //Este método contém a lógica que será executada APÓS o atraso
    private void handleRecordingFinished() {
        if (currentSessionDir != null) {
            SharedPreferences prefs = getApplication().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE);
            boolean isAutoSend = prefs.getBoolean(SettingsFragment.KEY_AUTO_SEND, false);
            if (isAutoSend) {
                uploadSessionFiles(currentSessionDir, true, true);
            } else {
                _navigateToDataFragment.setValue(currentSessionDir.getAbsolutePath());
            }
        }
    }

    private void initializeSensorsFromPreferences() {
        if (recordingService == null) return; // Verificação de segurança

        SharedPreferences prefs = getApplication().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE);
        boolean isAccelEnabled = prefs.getBoolean("sensor_accel_enabled", true);
        boolean isGyroEnabled = prefs.getBoolean("sensor_gyro_enabled", true);
        boolean isAhrsEnabled = prefs.getBoolean("sensor_ahrs_enabled", true);

        // As chamadas agora vão para o serviço
        recordingService.toggleAccelerometer(isAccelEnabled);
        recordingService.toggleGyroscope(isGyroEnabled);
        recordingService.toggleAhrs(isAhrsEnabled);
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

    public void onDataFragmentNavigationComplete() { _navigateToDataFragment.setValue(null); }
    public void onToastMessageShown() { _toastMessage.setValue(null); }
    public void onUploadNavigationComplete() { _uploadFinished.setValue(false); }

    // Callbacks de Dados
    @Override
    public void onLocationUpdate(Location location) { _locationData.postValue(location); }
    @Override
    public void onAccelerometerData(float x, float y, float z) { _accelData.postValue(new float[]{x, y, z}); }
    @Override
    public void onGyroscopeData(float x, float y, float z) { _gyroData.postValue(new float[]{x, y, z}); }
    @Override
    public void onAhrsData(float pitch, float roll, float yaw) { _ahrsData.postValue(new float[]{pitch, roll, yaw}); }

    // GPS Lifecycle
    public void startGpsUpdates() {
        if (recordingService != null) {
            recordingService.startGpsUpdates();
        }
    }

    public void stopGpsUpdates() {
        if (recordingService != null) {
            recordingService.stopGpsUpdates();
        }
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

    public LiveData<Location> getLocationData() {
        return locationData;
    }

    //Método Auxiliar
    private int getFrequency(String key) {
        SharedPreferences prefs = getApplication().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(key, SensorManager.SENSOR_DELAY_GAME);
    }
}