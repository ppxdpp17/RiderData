package com.example.appdrawer;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.util.Locale;

public class GPSHandler {

    public interface GPSDataListener {
        void onLocationUpdate(Location location);
    }

    private final FusedLocationProviderClient fusedLocationClient; // Novo cliente
    private final Context context;
    private final FileHandler fileHandler;
    private GPSDataListener listener;
    private final LocationCallback locationCallback; // Novo callback

    public GPSHandler(Context context, FileHandler fileHandler, GPSDataListener listener) {
        this.context = context;
        this.fileHandler = fileHandler;
        this.listener = listener;

        // Inicializa o novo cliente
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(context);

        // Define o que acontece quando uma nova localização é recebida
        this.locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                for (Location location : locationResult.getLocations()) {
                    if (location != null) {
                        // Chamamos os mesmos métodos que antes
                        handleLocationUpdate(location);
                    }
                }
            }
        };
    }

    public void startLocationUpdates() {
        // Cria o pedido de localização
        LocationRequest locationRequest = new LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY, // Queremos a máxima precisão
                500) // Intervalo desejado de 500ms
                .setWaitForAccurateLocation(true) // Espera por uma boa localização (mas será mais rápido que o GPS puro)
                .setMinUpdateIntervalMillis(100) // Intervalo mínimo de 100ms
                .build();

        // Verifica as permissões (essencial para o FusedLocationProvider)
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.e("GPSHandler", "Permissão de localização em falta. Não é possível iniciar updates.");
            return;
        }

        // Inicia os pedidos de localização
        fusedLocationClient.requestLocationUpdates(locationRequest,
                locationCallback,
                Looper.getMainLooper()); // Usa a thread principal
    }

    public void stopLocationUpdates() {
        // Para os pedidos de localização
        fusedLocationClient.removeLocationUpdates(locationCallback);
    }

    // Método privado para lidar com a localização (chamado pelo callback)
    private void handleLocationUpdate(Location location) {
        if (listener != null) {
            listener.onLocationUpdate(location);
        }

        if (fileHandler != null && fileHandler.isRecording()) {
            float speedKmh = location.getSpeed() * 3.6f;

            // --- CORREÇÃO DE DADOS IMPORTANTE ---
            // O seu SensorHandler usa `event.timestamp` (nanossegundos desde o boot).
            // O seu GPSHandler antigo usava `System.currentTimeMillis()` (tempo UTC).
            // Os seus dados estavam dessincronizados!
            // O `location.getElapsedRealtimeNanos()` dá-nos o mesmo relógio dos sensores.
            long timestampNanos = location.getElapsedRealtimeNanos();

            String line = String.format(Locale.US, "GPS,%d,%.8f,%.8f,%.2f\n",
                    timestampNanos, // Usar o timestamp correto
                    location.getLatitude(),
                    location.getLongitude(),
                    speedKmh);
            fileHandler.writeData(line);
        }
    }

    public void setListener(GPSDataListener newListener) {
        this.listener = newListener;
    }
}