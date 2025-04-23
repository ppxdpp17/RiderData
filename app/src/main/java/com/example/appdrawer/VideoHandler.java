package com.example.appdrawer;

import android.app.Activity;
import android.content.Context;
import android.hardware.Camera;
import android.media.CamcorderProfile;
import android.media.MediaRecorder;
import android.os.Environment;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.widget.Toast;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class VideoHandler {
    private Camera camera;
    private File sessionDir;

    private MediaRecorder mediaRecorder;
    private boolean isRecording = false;
    private SurfaceHolder surfaceHolder;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
    private Context context;

    //Conexão com o Context e com o surfaceHolder
    public VideoHandler(Context context, SurfaceHolder surfaceHolder) {
        this.context = context;
        this.surfaceHolder = surfaceHolder;
    }

    //Metodo para iniciar somente a preview da câmera
    public void startPreview() {
        try {
            camera = Camera.open();
            Camera.Parameters params = camera.getParameters();
            if (params.getSupportedFocusModes().contains(Camera.Parameters.FOCUS_MODE_AUTO)) {
                params.setFocusMode(Camera.Parameters.FOCUS_MODE_AUTO);
            }
            if (params.getSupportedFocusModes().contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE)) {
                params.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
            }
            camera.setParameters(params);

            setCameraDisplayOrientation();  //Usar a câmara no modo landscape

            camera.setPreviewDisplay(surfaceHolder);
            camera.startPreview();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    //Metodo para iniciar a gravação de vídeo (assumindo que a preview já está ativa)
    public void startVideoRecording(File sessionDir) {
        try {
            //Supondo que a câmera já esteja aberta e com preview iniciado
            camera.unlock();
            mediaRecorder = new MediaRecorder();
            mediaRecorder.setCamera(camera);
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.CAMCORDER);
            mediaRecorder.setVideoSource(MediaRecorder.VideoSource.CAMERA);
            mediaRecorder.setProfile(CamcorderProfile.get(CamcorderProfile.QUALITY_HIGH));

            //File mediaStorageDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "MyCameraApp");
            if (!sessionDir.exists() && !sessionDir.mkdirs()) {
                Toast.makeText(context, "Falha ao criar diretório de vídeo", Toast.LENGTH_SHORT).show();
                return;
            }

            String timeStamp = dateFormat.format(new Date());
            String videoFileName = "sensor_data" + timeStamp + ".mp4";
            File mediaFile = new File(sessionDir, videoFileName);
            mediaRecorder.setOutputFile(mediaFile.getAbsolutePath());

            mediaRecorder.prepare();
            mediaRecorder.start();
            isRecording = true;
            Toast.makeText(context, "Gravação iniciada", Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(context, "Erro ao iniciar a gravação", Toast.LENGTH_SHORT).show();
        }
    }

    //Parar a gravação do vídeo
    public void stopVideoRecording() {
        if (isRecording) {
            try {
                mediaRecorder.stop();
                mediaRecorder.release();
                camera.lock();
                camera.startPreview();
                isRecording = false;
                Toast.makeText(context, "Gravação encerrada", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(context, "Erro ao encerrar a gravação", Toast.LENGTH_SHORT).show();
            }
        }
    }

    //Metodo criado para usar a camara no modo landscape
    private void setCameraDisplayOrientation() {
        Camera.CameraInfo cameraInfo = new Camera.CameraInfo();
        Camera.getCameraInfo(Camera.CameraInfo.CAMERA_FACING_BACK, cameraInfo);
        int rotation = ((Activity) context).getWindowManager().getDefaultDisplay().getRotation();
        int degrees = 0;
        switch (rotation) {
            case Surface.ROTATION_0:   degrees = 0; break;
            case Surface.ROTATION_90:  degrees = 90; break;
            case Surface.ROTATION_180: degrees = 180; break;
            case Surface.ROTATION_270: degrees = 270; break;
        }
        int result;
        if (cameraInfo.facing == Camera.CameraInfo.CAMERA_FACING_FRONT) {
            result = (cameraInfo.orientation + degrees) % 360;
            result = (360 - result) % 360;
        } else {
            result = (cameraInfo.orientation - degrees + 360) % 360;
        }
        camera.setDisplayOrientation(result);
    }
}