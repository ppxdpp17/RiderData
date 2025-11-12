package com.example.appdrawer;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.util.Log;
import android.view.View;

import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.FileOutputOptions;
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
import java.util.Locale;

public class VideoHandler {

    private final Context context;
    private final LifecycleOwner serviceLifecycleOwner; // Ciclo de vida do Serviço
    private final ProcessCameraProvider cameraProvider;

    private final Preview preview;
    private final VideoCapture<Recorder> videoCapture;
    private Recording activeRecording;

    // Flag para garantir que ligamos a câmara ao serviço apenas UMA VEZ
    private boolean isCameraBoundToService = false;

    public VideoHandler(Context context, LifecycleOwner serviceLifecycleOwner, ProcessCameraProvider cameraProvider) {
        this.context = context;
        this.serviceLifecycleOwner = serviceLifecycleOwner;
        this.cameraProvider = cameraProvider;

        // 1. Criar os "casos de uso" (são apenas objetos)
        preview = new Preview.Builder().build();
        Recorder recorder = new Recorder.Builder()
                .setQualitySelector(QualitySelector.from(Quality.HIGHEST))
                .build();
        videoCapture = VideoCapture.withOutput(recorder);
    }

    // Método chamado pelo Serviço para ligar a câmara ao seu próprio ciclo de vida
    // Isto mantém a câmara viva em segundo plano
    public void bindCameraToServiceLifecycle() {
        if (isCameraBoundToService) return; // Já está ligado

        try {
            Log.d("VideoHandler", "Ligando a câmara ao ciclo de vida do Serviço.");
            cameraProvider.unbindAll(); // Limpa tudo antes da primeira ligação

            CameraSelector cameraSelector = new CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_BACK).build();

            // Liga AMBOS (Preview e VideoCapture) ao ciclo de vida do SERVIÇO
            cameraProvider.bindToLifecycle(serviceLifecycleOwner, cameraSelector, preview, videoCapture);
            isCameraBoundToService = true;

        } catch (Exception e) {
            Log.e("VideoHandler", "Falha ao ligar câmara ao serviço", e);
        }
    }

    // Método chamado em onResume() do Fragmento
    public void linkPreviewToFragment(PreviewView previewView) {
        // 1. Garante que a câmara está ligada ao serviço
        bindCameraToServiceLifecycle();

        previewView.setVisibility(View.VISIBLE);
        previewView.bringToFront();
        previewView.requestLayout();

        // 2. Apenas liga a SUPERFÍCIE da UI ao caso de uso "Preview" (que já existe)
        Log.d("VideoHandler", "Ligando a preview do Fragmento.");
        preview.setSurfaceProvider(previewView.getSurfaceProvider());
    }

    // Método chamado em onPause() do Fragmento
    public void unlinkPreviewFromFragment() {
        // Apenas desliga a SUPERFÍCIE, NUNCA chama unbindAll()
        Log.d("VideoHandler", "Desligando a preview do Fragmento.");
        preview.setSurfaceProvider(null);
    }

    // O método de gravação agora é muito mais simples
    @SuppressLint("MissingPermission")
    public void startVideoRecording(File sessionDir) {
        if (videoCapture == null) {
            Log.e("VideoHandler", "VideoCapture não está inicializado!");
            return;
        }

        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(System.currentTimeMillis());
        String videoFileName = "video_" + timeStamp + ".mp4";
        final File videoFile = new File(sessionDir, videoFileName);

        FileOutputOptions fileOutputOptions = new FileOutputOptions.Builder(videoFile).build();
        PendingRecording pendingRecording = videoCapture.getOutput()
                .prepareRecording(context, fileOutputOptions);

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            pendingRecording.withAudioEnabled();
        } else {
            Log.w("VideoHandler", "Permissão RECORD_AUDIO não concedida. Gravando vídeo sem áudio.");
        }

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
        // NÃO desligamos o videoCapture. Ele fica ligado ao serviço até o serviço ser destruído.
    }
}