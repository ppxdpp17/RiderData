package com.example.appdrawer;

import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import com.github.anastr.speedviewlib.ImageSpeedometer;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.graphics.Insets;
import java.text.DecimalFormat;

public class UIHandler {
    private TextView tvAccelX, tvAccelY, tvAccelZ;
    private TextView tvGyroX, tvGyroY, tvGyroZ;
    private TextView tvAHRSpitch, tvAHRSroll, tvAHRSyaw;
    private TextView tvGPSlat, tvGPSlong, tvSpeed;
    private ImageSpeedometer imageSpeedometer;
    private DrawerLayout drawerLayout;
    private ImageButton buttonDrawerToggle, buttonDrawerClose;
    private View rootView;

    //Conexão com todos os elementos do UI
    public UIHandler(View rootView, TextView tvAccelX, TextView tvAccelY, TextView tvAccelZ,
                     TextView tvGyroX, TextView tvGyroY, TextView tvGyroZ,
                     TextView tvAHRSpitch, TextView tvAHRSroll, TextView tvAHRSyaw,
                     TextView tvGPSlat, TextView tvGPSlong, TextView tvSpeed,
                     ImageSpeedometer imageSpeedometer,
                     DrawerLayout drawerLayout, ImageButton buttonDrawerToggle, ImageButton buttonDrawerClose) {
        this.rootView = rootView;
        this.tvAccelX = tvAccelX;
        this.tvAccelY = tvAccelY;
        this.tvAccelZ = tvAccelZ;
        this.tvGyroX = tvGyroX;
        this.tvGyroY = tvGyroY;
        this.tvGyroZ = tvGyroZ;
        this.tvAHRSpitch = tvAHRSpitch;
        this.tvAHRSroll = tvAHRSroll;
        this.tvAHRSyaw = tvAHRSyaw;
        this.tvGPSlat = tvGPSlat;
        this.tvGPSlong = tvGPSlong;
        this.tvSpeed = tvSpeed;
        this.imageSpeedometer = imageSpeedometer;
        this.drawerLayout = drawerLayout;
        this.buttonDrawerToggle = buttonDrawerToggle;
        this.buttonDrawerClose = buttonDrawerClose;

        initDrawer();
        adjustLayoutForNavigationBar();
        hideSystemUI();
    }

    //Métodos para iniciar o botão de abrir a "drawer"
    private void initDrawer() {
        buttonDrawerToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                drawerLayout.open();
            }
        });
        buttonDrawerClose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                drawerLayout.close();
            }
        });
    }

    //Modo fullscreen
    private void adjustLayoutForNavigationBar() {
        ViewCompat.setOnApplyWindowInsetsListener(drawerLayout, (view, windowInsets) -> {
            WindowInsetsCompat insets = WindowInsetsCompat.toWindowInsetsCompat(windowInsets.toWindowInsets());
            Insets systemInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(0, 0, 0, systemInsets.bottom);
            return insets;
        });
    }

    //Ocultar barra de navegação
    public void hideSystemUI() {
        WindowInsetsControllerCompat windowInsetsController = ViewCompat.getWindowInsetsController(rootView);
        if (windowInsetsController != null) {
            windowInsetsController.hide(WindowInsetsCompat.Type.systemBars());
            windowInsetsController.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
    }

    //Atualizar sensores no UI
    public void updateAccelerometer(float x, float y, float z) {
        DecimalFormat df = new DecimalFormat("#.###");
        tvAccelX.setText("X: " + df.format(x));
        tvAccelY.setText("Y: " + df.format(y));
        tvAccelZ.setText("Z: " + df.format(z));
    }

    public void updateGyroscope(float x, float y, float z) {
        DecimalFormat df = new DecimalFormat("#.###");
        tvGyroX.setText("X: " + df.format(x));
        tvGyroY.setText("Y: " + df.format(y));
        tvGyroZ.setText("Z: " + df.format(z));
    }

    public void updateAHRS(float pitch, float roll, float yaw) {
        DecimalFormat df = new DecimalFormat("#.###");
        tvAHRSpitch.setText("Pitch: " + df.format(pitch));
        tvAHRSroll.setText("Roll: " + df.format(roll));
        tvAHRSyaw.setText("Yaw: " + df.format(yaw));
    }

    public void updateGPS(float latitude, float longitude, float speed) {
        DecimalFormat df = new DecimalFormat("#.###");
        tvGPSlat.setText("Latitude: " + df.format(latitude));
        tvGPSlong.setText("Longitude: " + df.format(longitude));
        DecimalFormat speedForm = new DecimalFormat("#");
        tvSpeed.setText(speedForm.format(speed));
        imageSpeedometer.speedTo(speed);
    }
}
