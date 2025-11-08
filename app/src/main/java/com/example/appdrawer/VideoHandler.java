package com.example.appdrawer;

import android.Manifest; // Importar
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager; // Importar
import android.util.Log;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.FileOutputOptions;
import androidx.camera.video.PendingRecording; // Importar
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
import java.util.Locale;

public class VideoHandler {

    private final Context context;
    private final LifecycleOwner lifecycleOwner;
    private final ProcessCameraProvider cameraProvider;

    private final Preview preview;
    private final VideoCapture<Recorder> videoCapture;
    private Recording activeRecording;

    public VideoHandler(Context context, LifecycleOwner lifecycleOwner, ProcessCameraProvider cameraProvider) {
        this.context = context;
        this.lifecycleOwner = lifecycleOwner;
        this.cameraProvider = cameraProvider;

        preview = new Preview.Builder().build();
        Recorder recorder = new Recorder.Builder()
                .setQualitySelector(QualitySelector.from(Quality.HIGHEST))
                .build();
        videoCapture = VideoCapture.withOutput(recorder);
    }

    public void linkPreview(PreviewView previewView) {
        try {
            cameraProvider.unbindAll();
            preview.setSurfaceProvider(previewView.getSurfaceProvider());
            CameraSelector cameraSelector = new CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_BACK).build();
            cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, videoCapture);
        } catch (Exception e) {
            Log.e("VideoHandler", "Falha ao ligar a preview", e);
        }
    }

    public void unlinkPreview() {
        try {
            cameraProvider.unbindAll();
        } catch (Exception e) {
            Log.e("VideoHandler", "Falha ao desligar a preview", e);
        }
    }

    // --- MÉTODO startVideoRecording() CORRIGIDO ---
    @SuppressLint("MissingPermission") // Vamos verificar a permissão manualmente
    public void startVideoRecording(File sessionDir) {
        if (videoCapture == null) {
            Log.e("VideoHandler", "VideoCapture não está inicializado!");
            return;
        }

        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(System.currentTimeMillis());
        String videoFileName = "video_" + timeStamp + ".mp4";
        final File videoFile = new File(sessionDir, videoFileName);

        FileOutputOptions fileOutputOptions = new FileOutputOptions.Builder(videoFile).build();

        // 1. Prepara a gravação, mas não a inicia
        PendingRecording pendingRecording = videoCapture.getOutput()
                .prepareRecording(context, fileOutputOptions);

        // 2. VERIFICA A PERMISSÃO DE ÁUDIO ANTES DE A ATIVAR
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            pendingRecording.withAudioEnabled();
        } else {
            // Se não tiver permissão, grava vídeo sem áudio em vez de crashar
            Log.w("VideoHandler", "Permissão RECORD_AUDIO não concedida. Gravando vídeo sem áudio.");
        }

        // 3. Inicia a gravação
        activeRecording = pendingRecording.start(ContextCompat.getMainExecutor(context), event -> {
            if (event instanceof VideoRecordEvent.Finalize) {
                VideoRecordEvent.Finalize finalizeEvent = (VideoRecordEvent.Finalize) event;
                if (finalizeEvent.hasError()) {
                    Log.e("VideoHandler", "Gravação de vídeo finalizada com erro. Código: " + finalizeEvent.getError());
                } else {
                    Log.d("VideoHandler", "Gravação de vídeo guardada em: " + videoFile.getAbsolutePath());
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
}