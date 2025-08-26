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
    private final PreviewView previewView;
    ContentValues contentValues = new ContentValues();
    private VideoCapture<Recorder> videoCapture;
    private Recording activeRecording;

    public VideoHandler(Context context, LifecycleOwner lifecycleOwner, PreviewView previewView) {
        this.context = context;
        this.lifecycleOwner = lifecycleOwner;
        this.previewView = previewView;
        startPreview();
    }

    //Inicia e configura a câmara para pré-visualização
    private void startPreview() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(context);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                //Configura a pré-visualização
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                //Configura o gravador de vídeo
                Recorder recorder = new Recorder.Builder()
                        .setQualitySelector(QualitySelector.from(Quality.HIGHEST))
                        .build();
                videoCapture = VideoCapture.withOutput(recorder);

                //Seleciona a câmara traseira
                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;

                //Desvincula tudo antes de vincular novamente
                cameraProvider.unbindAll();

                //Vincula os casos de uso (preview, video) ao ciclo de vida
                cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, videoCapture);

            } catch (ExecutionException | InterruptedException e) {
                Log.e("VideoHandler", "Falha ao iniciar a câmara", e);
            }
        }, ContextCompat.getMainExecutor(context));
    }

    //Inicia a gravação de vídeo
    // Dentro de VideoHandler.java

    @SuppressLint("MissingPermission")
    public void startVideoRecording(File sessionDir) {
        if (videoCapture == null) return;

        //Nome do vídeo
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(System.currentTimeMillis());
        String videoFileName = "video_" + timeStamp + ".mp4";
        final File videoFile = new File(sessionDir, videoFileName); //'final' para ser usado no callback

        //Usar FileOutputOptions para especificar o caminho exato do ficheiro
        FileOutputOptions outputOptions = new FileOutputOptions.Builder(videoFile).build();

        //Iniciar a gravação
        activeRecording = videoCapture.getOutput()
                .prepareRecording(context, outputOptions)
                .withAudioEnabled()
                .start(ContextCompat.getMainExecutor(context), new Consumer<VideoRecordEvent>() {
                    @Override
                    public void accept(VideoRecordEvent event) {
                        if (event instanceof VideoRecordEvent.Finalize) {
                            if (((VideoRecordEvent.Finalize) event).hasError()) {
                                Log.e("VideoHandler", "Gravação finalizada com erro: " +
                                        ((VideoRecordEvent.Finalize) event).getError());
                            }

                        }
                    }
                });

        Toast.makeText(context, "Gravação iniciada.", Toast.LENGTH_SHORT).show();
    }

    //Para a gravação de vídeo
    public void stopVideoRecording() {
        if (activeRecording != null) {
            activeRecording.stop();
            activeRecording = null;
            Toast.makeText(context, "Gravação encerrada.", Toast.LENGTH_SHORT).show();
        }
    }
}