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
            // Garante que a câmara está livre antes de ligar os nossos casos de uso
            cameraProvider.unbindAll();

            preview.setSurfaceProvider(previewView.getSurfaceProvider());
            CameraSelector cameraSelector = new CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_BACK).build();

            // Liga AMBOS os casos de uso (Preview e VideoCapture) à câmara.
            // Isto é crucial para que a sessão da câmara esteja pronta tanto para ver como para gravar.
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

    //Inicia a gravação de vídeo
    @SuppressLint("MissingPermission")
    public void startVideoRecording(File sessionDir) {
        if (videoCapture == null) {
            Log.e("VideoHandler", "VideoCapture não está inicializado!");
            return;
        }

        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(System.currentTimeMillis());
        String videoFileName = "video_" + timeStamp + ".mp4";
        final File videoFile = new File(sessionDir, videoFileName);

        activeRecording = videoCapture.getOutput()
                .prepareRecording(context, new FileOutputOptions.Builder(videoFile).build())
                .withAudioEnabled()
                .start(ContextCompat.getMainExecutor(context), event -> {
                    if (event instanceof VideoRecordEvent.Finalize) {
                        if (((VideoRecordEvent.Finalize) event).hasError()) {
                            Log.e("VideoHandler", "Gravação de vídeo finalizada com erro.");
                        } else {
                            Log.d("VideoHandler", "Gravação de vídeo guardada.");
                        }
                    }
                });
    }

    //Para a gravação de vídeo
    public void stopVideoRecording() {
        if (activeRecording != null) {
            activeRecording.stop();
            activeRecording = null;
        }
    }
}