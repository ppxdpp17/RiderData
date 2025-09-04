package com.example.appdrawer;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.Spinner;

import android.hardware.SensorManager;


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
    private Spinner spinnerAccel, spinnerGyro, spinnerAhrs;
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
        setupSpinners();
        loadSettings();
        setupListeners();
    }

    //Método para ligar as variáveis aos componentes do XML
    private void initViews(View view) {
        spinnerAccel = view.findViewById(R.id.spinnerAccel);
        spinnerGyro = view.findViewById(R.id.spinnerGyro);
        spinnerAhrs = view.findViewById(R.id.spinnerAhrs);
        switchLocal = view.findViewById(R.id.switchLocal);
        switchServer = view.findViewById(R.id.switchServer);
        checkBuraco = view.findViewById(R.id.checkBuraco);
        checkAgressiva = view.findViewById(R.id.checkAgressiva);
        checkLomba = view.findViewById(R.id.checkLomba);
    }

    //Método para carregar as preferências guardadas (ou por default) e atualizar a UI
    private void loadSettings() {
        //Frequências (com um valor padrão de 100Hz se nada estiver guardado)
        spinnerAccel.setSelection(getSelectionForDelay(sharedPreferences.getInt(KEY_ACCEL_FREQ, SensorManager.SENSOR_DELAY_FASTEST)));
        spinnerGyro.setSelection(getSelectionForDelay(sharedPreferences.getInt(KEY_GYRO_FREQ, SensorManager.SENSOR_DELAY_FASTEST)));
        spinnerAhrs.setSelection(getSelectionForDelay(sharedPreferences.getInt(KEY_AHRS_FREQ, SensorManager.SENSOR_DELAY_GAME)));

        //Opções de armazenamento (local por default)
        switchLocal.setChecked(sharedPreferences.getBoolean(KEY_LOCAL_STORAGE, true));
        switchServer.setChecked(sharedPreferences.getBoolean(KEY_AUTO_SEND, false));

        //Carregar alertas (apenas condução agressiva por default
        checkBuraco.setChecked(sharedPreferences.getBoolean(KEY_BURACO, false));
        checkAgressiva.setChecked(sharedPreferences.getBoolean(KEY_AGRESsiva, true));
        checkLomba.setChecked(sharedPreferences.getBoolean(KEY_LOMBA, false));

    }

    private void setupSpinners() {
        // Cria um adaptador com as opções do strings.xml
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                requireContext(),
                R.array.sampling_rate_options,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        // Aplica o adaptador a todos os spinners
        spinnerAccel.setAdapter(adapter);
        spinnerGyro.setAdapter(adapter);
        spinnerAhrs.setAdapter(adapter);
    }

    //Método para configurar os listeners que guardam as alterações
    private void setupListeners() {
        SharedPreferences.Editor editor = sharedPreferences.edit();


        spinnerAccel.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                editor.putInt(KEY_ACCEL_FREQ, getDelayForSelection(position)).apply();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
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

    //Métodos auxiliares para mapear posição <-> constante
    private int getDelayForSelection(int position) {
        switch (position) {
            case 0: return SensorManager.SENSOR_DELAY_NORMAL;
            case 1: return SensorManager.SENSOR_DELAY_UI;
            case 2: return SensorManager.SENSOR_DELAY_GAME;
            case 3: default: return SensorManager.SENSOR_DELAY_FASTEST;
        }
    }

    private int getSelectionForDelay(int delay) {
        switch (delay) {
            case SensorManager.SENSOR_DELAY_NORMAL: return 0;
            case SensorManager.SENSOR_DELAY_UI: return 1;
            case SensorManager.SENSOR_DELAY_GAME: return 2;
            case SensorManager.SENSOR_DELAY_FASTEST: default: return 3;
        }
    }
}