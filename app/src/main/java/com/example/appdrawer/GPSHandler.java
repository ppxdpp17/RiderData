package com.example.appdrawer;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import androidx.core.app.ActivityCompat;
import java.util.Locale;

public class GPSHandler implements LocationListener {

    public interface GPSDataListener {
        void onLocationUpdate(Location location);
    }

    private LocationManager locationManager;
    private Context context;
    private FileHandler fileHandler;
    private GPSDataListener listener;

    public GPSHandler(Context context, FileHandler fileHandler, GPSDataListener listener) {
        this.context = context;
        this.fileHandler = fileHandler;
        this.listener = listener;
        locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
    }

    public void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, this); //Atualiza a cada 500ms ou 1 metro
    }

    public void stopLocationUpdates() {
        if (locationManager != null) {
            locationManager.removeUpdates(this);
        }
    }

    @Override
    public void onLocationChanged(Location location) {
        if (listener != null) {
            listener.onLocationUpdate(location);
        }

        if (fileHandler != null && fileHandler.isRecording()) {
            float speedKmh = location.getSpeed() * 3.6f;
            String line = String.format(Locale.US, "GPS,%d,%.8f,%.8f,%.2f\n",
                    System.currentTimeMillis(),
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