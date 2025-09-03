package com.example.appdrawer;

import android.app.Application;
import android.location.Location;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

public class MainViewModel extends AndroidViewModel implements GPSHandler.GPSDataListener {

    private GPSHandler gpsHandler;
    private final MutableLiveData<Location> locationData = new MutableLiveData<>();

    public MainViewModel(@NonNull Application application) {
        super(application);
        //Assim o FileHandler é acedido através da sua instância única
        FileHandler fileHandler = FileHandler.getInstance(application);
        gpsHandler = new GPSHandler(application, fileHandler, this);
    }

    public LiveData<Location> getLocationData() {
        return locationData;
    }

    public void startGpsUpdates() {
        gpsHandler.startLocationUpdates();
    }

    public void stopGpsUpdates() {
        gpsHandler.stopLocationUpdates();
    }

    @Override
    public void onLocationUpdate(Location location) {
        //Atualiza o LiveData, que irá notificar todos os observers (os nossos fragments)
        locationData.postValue(location);
    }
}