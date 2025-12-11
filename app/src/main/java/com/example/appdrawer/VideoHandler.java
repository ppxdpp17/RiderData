package com.example.appdrawer;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.util.Log;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.FileOutputOptions;
import androidx.camera.video.FallbackStrategy;
import androidx.camera.video.PendingRecording;
import androidx.camera.video.Quality;
import androidx.camera.video.QualitySelector;
import androidx.camera.video.Recorder;
import androidx.camera.video.Recording;
import androidx.camera.video.VideoCapture;
import androidx.camera.video.VideoRecordEvent;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Locale;

public class VideoHandler {

    private final Context context;
    private final LifecycleOwner serviceLifecycleOwner;
    private final ProcessCameraProvider cameraProvider;

    private final Preview preview;
    private final VideoCapture<Recorder> videoCapture;
    private Recording activeRecording;

    private boolean isCameraBoundToService = false;

    public VideoHandler(Context context, LifecycleOwner serviceLifecycleOwner, ProcessCameraProvider cameraProvider) {
        this.context = context;
        this.serviceLifecycleOwner = serviceLifecycleOwner;
        this.cameraProvider = cameraProvider;

        preview = new Preview.Builder().build();

        // Configuração de qualidade FHD
        QualitySelector qualitySelector = QualitySelector.fromOrderedList(
                Arrays.asList(Quality.FHD, Quality.HD, Quality.SD),
                FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
        );

        Recorder recorder = new Recorder.Builder()
                .setQualitySelector(qualitySelector)
                .build();
        videoCapture = VideoCapture.withOutput(recorder);
    }

    public void bindCameraToServiceLifecycle() {
        if (isCameraBoundToService) return;

        try {
            Log.d("VideoHandler", "A LIGAR câmara (bind).");
            cameraProvider.unbindAll();

            CameraSelector cameraSelector = new CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_BACK).build();

            cameraProvider.bindToLifecycle(serviceLifecycleOwner, cameraSelector, preview, videoCapture);
            isCameraBoundToService = true;

        } catch (Exception e) {
            Log.e("VideoHandler", "Falha ao ligar câmara", e);
        }
    }

    // --- NOVO MÉTODO PARA DESLIGAR A CÂMARA ---
    public void unbindCamera() {
        if (!isCameraBoundToService) return;

        try {
            Log.d("VideoHandler", "A DESLIGAR câmara (unbind).");
            cameraProvider.unbindAll();
            isCameraBoundToService = false;
        } catch (Exception e) {
            Log.e("VideoHandler", "Falha ao desligar câmara", e);
        }
    }

    public void linkPreviewToFragment(PreviewView previewView) {
        // Garante que a câmara está ligada antes de mostrar a preview
        bindCameraToServiceLifecycle();

        previewView.setVisibility(android.view.View.VISIBLE);
        // previewView.bringToFront(); // Pode não ser necessário e causar problemas de layout
        // previewView.requestLayout();

        Log.d("VideoHandler", "A ligar superfície de preview.");
        preview.setSurfaceProvider(previewView.getSurfaceProvider());
    }

    public void unlinkPreviewFromFragment() {
        Log.d("VideoHandler", "A desligar superfície de preview.");
        preview.setSurfaceProvider(null);

        // NOTA: Não desligamos a câmara aqui.
        // A decisão de desligar (unbind) é feita pelo Serviço,
        // dependendo se estamos a gravar ou não.
    }

    @SuppressLint("MissingPermission")
    public void startVideoRecording(File sessionDir) {
        if (videoCapture == null) return;

        // Garante que a câmara está ligada antes de gravar
        bindCameraToServiceLifecycle();

        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(System.currentTimeMillis());
        String videoFileName = "video_" + timeStamp + ".mp4";
        final File videoFile = new File(sessionDir, videoFileName);

        FileOutputOptions fileOutputOptions = new FileOutputOptions.Builder(videoFile).build();
        PendingRecording pendingRecording = videoCapture.getOutput()
                .prepareRecording(context, fileOutputOptions);

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            pendingRecording.withAudioEnabled();
        }

        activeRecording = pendingRecording.start(ContextCompat.getMainExecutor(context), event -> {
            if (event instanceof VideoRecordEvent.Finalize) {
                VideoRecordEvent.Finalize finalizeEvent = (VideoRecordEvent.Finalize) event;
                if (finalizeEvent.hasError()) {
                    Log.e("VideoHandler", "Erro gravação: " + finalizeEvent.getError());
                } else {
                    Log.d("VideoHandler", "Vídeo guardado: " + videoFile.getAbsolutePath());
                }
            }
        });
    }

    public void stopVideoRecording() {
        if (activeRecording != null) {
            activeRecording.stop();
            activeRecording = null;
        }
    }

    // Método auxiliar para o Serviço saber se estamos a gravar
    public boolean isRecording() {
        return activeRecording != null;
    }
}