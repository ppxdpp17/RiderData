package com.example.appdrawer;

import android.app.Activity;
import android.content.pm.PackageManager;
import androidx.core.app.ActivityCompat;

public class PermissionHandler {
    private Activity activity;
    private String[] requiredPermissions;
    private static final int PERMISSION_REQUEST_CODE = 100;

    //Recebe a Activity e a lista de permissões necessárias
    public PermissionHandler(Activity activity, String[] requiredPermissions) {
        this.activity = activity;
        this.requiredPermissions = requiredPermissions;
    }

    //Metodo para verificar se todas as permissões foram concedidas
    public boolean arePermissionsGranted() {
        for (String permission : requiredPermissions) {
            if (ActivityCompat.checkSelfPermission(activity, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    //No caso de não terem sido concedidas, solicita-as
    public void requestPermissions() {
        ActivityCompat.requestPermissions(activity, requiredPermissions, PERMISSION_REQUEST_CODE);
    }
}

