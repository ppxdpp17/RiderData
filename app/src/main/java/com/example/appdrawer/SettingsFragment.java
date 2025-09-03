package com.example.appdrawer;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.slider.Slider;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class SettingsFragment extends Fragment {

    //Chaves para guardar as preferências
    public static final String PREFS_NAME = "AppDrawerPrefs";
    public static final String KEY_ACCEL_FREQ = "accel_freq";
    public static final String KEY_GYRO_FREQ = "gyro_freq";
    public static final String KEY_AHRS_FREQ = "ahrs_freq";
    public static final String KEY_LOCAL_STORAGE = "local_storage";
    public static final String KEY_AUTO_SEND = "auto_send";
    public static final String KEY_BURACO = "buraco";
    public static final String KEY_AGRESsiva = "agressiva";
    public static final String KEY_LOMBA = "lomba";
    public static final String KEY_SHOW_ACCEL_CHART = "show_accel_chart";
    public static final String KEY_SHOW_GYRO_CHART = "show_gyro_chart";
    public static final String KEY_SHOW_AHRS_CHART = "show_ahrs_chart";


    private SharedPreferences sharedPreferences;

    //Componentes da UI
    private Slider sliderAccel, sliderGyro, sliderAhrs;
    private SwitchMaterial switchLocal, switchServer;
    private CheckBox checkBuraco, checkAgressiva, checkLomba;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        //Inicializa o SharedPreferences
        sharedPreferences = requireActivity().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        initViews(view);
        loadSettings();
        setupListeners();
    }

    //Método para ligar as variáveis aos componentes do XML
    private void initViews(View view) {
        sliderAccel = view.findViewById(R.id.sliderAccel);
        sliderGyro = view.findViewById(R.id.sliderGyro);
        sliderAhrs = view.findViewById(R.id.sliderAhrs);
        switchLocal = view.findViewById(R.id.switchLocal);
        switchServer = view.findViewById(R.id.switchServer);
        checkBuraco = view.findViewById(R.id.checkBuraco);
        checkAgressiva = view.findViewById(R.id.checkAgressiva);
        checkLomba = view.findViewById(R.id.checkLomba);
    }

    //Método para carregar as preferências guardadas (ou por default) e atualizar a UI
    private void loadSettings() {
        //Frequências (com um valor padrão de 100Hz se nada estiver guardado)
        sliderAccel.setValue(sharedPreferences.getFloat(KEY_ACCEL_FREQ, 100.0f));
        sliderGyro.setValue(sharedPreferences.getFloat(KEY_GYRO_FREQ, 100.0f));
        sliderAhrs.setValue(sharedPreferences.getFloat(KEY_AHRS_FREQ, 100.0f));

        //Opções de armazenamento (local por default)
        switchLocal.setChecked(sharedPreferences.getBoolean(KEY_LOCAL_STORAGE, true));
        switchServer.setChecked(sharedPreferences.getBoolean(KEY_AUTO_SEND, false));

        //Carregar alertas (apenas condução agressiva por default
        checkBuraco.setChecked(sharedPreferences.getBoolean(KEY_BURACO, false));
        checkAgressiva.setChecked(sharedPreferences.getBoolean(KEY_AGRESsiva, true));
        checkLomba.setChecked(sharedPreferences.getBoolean(KEY_LOMBA, false));

    }

    //Método para configurar os listeners que guardam as alterações
    private void setupListeners() {
        SharedPreferences.Editor editor = sharedPreferences.edit();

        sliderAccel.addOnChangeListener((slider, value, fromUser) -> {
            editor.putFloat(KEY_ACCEL_FREQ, value).apply();
        });

        sliderGyro.addOnChangeListener((slider, value, fromUser) -> {
            editor.putFloat(KEY_GYRO_FREQ, value).apply();
        });

        sliderAhrs.addOnChangeListener((slider, value, fromUser) -> {
            editor.putFloat(KEY_AHRS_FREQ, value).apply();
        });

        switchLocal.setOnCheckedChangeListener((buttonView, isChecked) -> {
            editor.putBoolean(KEY_LOCAL_STORAGE, isChecked).apply();
        });

        switchServer.setOnCheckedChangeListener((buttonView, isChecked) -> {
            editor.putBoolean(KEY_AUTO_SEND, isChecked).apply();
        });

        //Adicionar listeners para os checkboxes aqui
        checkBuraco.setOnCheckedChangeListener((buttonView, isChecked) -> {
            editor.putBoolean(KEY_BURACO, isChecked).apply();
        });

        checkAgressiva.setOnCheckedChangeListener((buttonView, isChecked) -> {
            editor.putBoolean(KEY_AGRESsiva, isChecked).apply();
        });

        checkLomba.setOnCheckedChangeListener((buttonView, isChecked) -> {
            editor.putBoolean(KEY_LOMBA, isChecked).apply();
        });

    }
}