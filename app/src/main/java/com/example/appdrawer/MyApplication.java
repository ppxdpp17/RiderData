package com.example.appdrawer;
import android.app.Application;
import org.osmdroid.config.Configuration;

public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Configura o User Agent para o OSMDroid
        // Isto é essencial para que os mapas carreguem
        Configuration.getInstance().setUserAgentValue(getPackageName());
    }
}