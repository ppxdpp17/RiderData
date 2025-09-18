package com.example.appdrawer;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.FileOutputOptions;
import androidx.camera.video.MediaStoreOutputOptions;
import androidx.camera.video.Quality;
import androidx.camera.video.QualitySelector;
import androidx.camera.video.Recorder;
import androidx.camera.video.Recording;
import androidx.camera.video.VideoCapture;
import androidx.camera.video.VideoRecordEvent;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.core.util.Consumer;
import androidx.lifecycle.LifecycleOwner;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

public class VideoHandler {

    private final Context context;
    private final LifecycleOwner lifecycleOwner;
    private PreviewView previewView;
    private final ProcessCameraProvider cameraProvider;

    // 1. Os "casos de uso" agora são variáveis de classe, criados apenas uma vez.
    private Preview preview;
    private VideoCapture<Recorder> videoCapture;
    private Recording activeRecording;

    public VideoHandler(Context context, LifecycleOwner lifecycleOwner, ProcessCameraProvider cameraProvider) {
        this.context = context;
        this.lifecycleOwner = lifecycleOwner;
        this.cameraProvider = cameraProvider;
        initializeUseCases();
    }

    private void initializeUseCases() {
        preview = new Preview.Builder().build();
        Recorder recorder = new Recorder.Builder()
                .setQualitySelector(QualitySelector.from(Quality.HIGHEST))
                .build();
        videoCapture = VideoCapture.withOutput(recorder);
    }

    public void attachPreview(PreviewView previewView) {
        try {
            cameraProvider.unbind(preview); // Desliga qualquer preview antiga
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            preview.setSurfaceProvider(previewView.getSurfaceProvider());
            CameraSelector cameraSelector = new CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_BACK).build();
            // Liga apenas a preview. O VideoCapture pode já estar ligado ou não.
            cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void detachPreview() {
        try {
            cameraProvider.unbind(preview);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void setPreviewView(PreviewView previewView) {
        this.previewView = previewView;
        startPreview(); // Inicia a preview assim que a recebe
    }

    //Inicia e configura a câmara para pré-visualização
    public void startPreview() {
        if (previewView == null || cameraProvider == null) return;

        cameraProvider.unbindAll(); // Garante que a câmara está livre

        Preview preview = new Preview.Builder().build();
        CameraSelector cameraSelector = new CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_BACK).build();

        Recorder recorder = new Recorder.Builder()
                .setQualitySelector(QualitySelector.from(Quality.HIGHEST))
                .build();
        videoCapture = VideoCapture.withOutput(recorder);

        try {
            cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, videoCapture);
            preview.setSurfaceProvider(previewView.getSurfaceProvider());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    //Inicia a gravação de vídeo
    @SuppressLint("MissingPermission")
    public void startVideoRecording(File sessionDir) {
        if (videoCapture == null) return;

        try {
            // Garante que o VideoCapture está ligado ao ciclo de vida
            CameraSelector cameraSelector = new CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_BACK).build();
            cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, videoCapture);
        } catch (Exception e) {
            // Pode dar erro se já estiver ligado, o que é OK.
            Log.d("VideoHandler", "VideoCapture já estava ligado.");
        }

        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(System.currentTimeMillis());
        String videoFileName = "video_" + timeStamp + ".mp4";
        final File videoFile = new File(sessionDir, videoFileName);

        activeRecording = videoCapture.getOutput()
                .prepareRecording(context, new FileOutputOptions.Builder(videoFile).build())
                .withAudioEnabled()
                .start(ContextCompat.getMainExecutor(context), event -> { /* ... o seu listener de eventos ... */ });
    }

    //Para a gravação de vídeo
    public void stopVideoRecording() {
        if (activeRecording != null) {
            activeRecording.stop();
            activeRecording = null;
        }
        try {
            // Desliga o VideoCapture para libertar recursos, mas mantém a preview se estiver visível
            cameraProvider.unbind(videoCapture);
        } catch (Exception e) {
            // Ignora
        }
    }
}