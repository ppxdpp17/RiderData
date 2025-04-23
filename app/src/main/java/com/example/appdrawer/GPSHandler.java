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
    private LocationManager locationManager;
    private Context context;
    private UIHandler uiHandler;
    private FileHandler fileHandler;

    //Ligação entre os vários handlers
    public GPSHandler(Context context, UIHandler uiHandler, FileHandler fileHandler) {
        this.context = context;
        this.uiHandler = uiHandler;
        this.fileHandler = fileHandler;
        locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
    }

    //Começar a receber dados do GPS
    public void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, this);
        }
    }

    //Parar com a receção de dados do GPS
    public void stopLocationUpdates() {
        if (locationManager != null) {
            locationManager.removeUpdates(this);
        }
    }

    //Atualizar dados do GPS continuamente
    @Override
    public void onLocationChanged(Location location) {
        float latitude = (float) location.getLatitude();
        float longitude = (float) location.getLongitude();
        float speedMeterPerSecond = location.getSpeed();
        float speedKilometerPerHour = speedMeterPerSecond * 3.6f;
        uiHandler.updateGPS(latitude, longitude, speedKilometerPerHour);
        if (fileHandler.isRecording()) {
            long time = System.currentTimeMillis();
            //Escrita no ficheiro CSV
            String line = String.format(Locale.getDefault(), "GPS," + time + "," + latitude + "," + longitude + "," + speedKilometerPerHour + "\n");
            fileHandler.writeData(line);
        }
    }

    //Métodos obrigatórios do GPS
    @Override
    public void onStatusChanged(String provider, int status, android.os.Bundle extras) {
    }

    @Override
    public void onProviderEnabled(String provider) {
    }

    @Override
    public void onProviderDisabled(String provider) {
    }
}