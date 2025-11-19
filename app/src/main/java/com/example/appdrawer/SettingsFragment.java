package com.example.appdrawer;

import android.app.AlertDialog;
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
import com.google.android.material.switchmaterial.SwitchMaterial;
import android.widget.Button; // Importar
import android.widget.CheckBox;
import android.widget.Toast; // Importar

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
    private SwitchMaterial switchLocal, switchServer;
    private CheckBox checkBuraco, checkAgressiva, checkLomba;
    private Button btnCalibrate; // O novo botão
    private AlertDialog progressDialog;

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
        //loadSettings();
        setupListeners();
    }

    //Método para ligar as variáveis aos componentes do XML
    private void initViews(View view) {
        //switchLocal = view.findViewById(R.id.switchLocal);
        //switchServer = view.findViewById(R.id.switchServer);
        //checkBuraco = view.findViewById(R.id.checkBuraco);
        //checkAgressiva = view.findViewById(R.id.checkAgressiva);
        //checkLomba = view.findViewById(R.id.checkLomba);

        // Ligar o novo botão (assumindo que tem o ID @id/btnCalibrate no XML)
        btnCalibrate = view.findViewById(R.id.btnCalibrate);
    }

    //Método para carregar as preferências guardadas (ou por default) e atualizar a UI
//    private void loadSettings() {
//        //Opções de armazenamento (local por default)
//        switchLocal.setChecked(sharedPreferences.getBoolean(KEY_LOCAL_STORAGE, true));
//        switchServer.setChecked(sharedPreferences.getBoolean(KEY_AUTO_SEND, false));
//
//        //Carregar alertas (apenas condução agressiva por default
//        checkBuraco.setChecked(sharedPreferences.getBoolean(KEY_BURACO, false));
//        checkAgressiva.setChecked(sharedPreferences.getBoolean(KEY_AGRESsiva, true));
//        checkLomba.setChecked(sharedPreferences.getBoolean(KEY_LOMBA, false));
//    }

    //Método para configurar os listeners que guardam as alterações
    private void setupListeners() {
        SharedPreferences.Editor editor = sharedPreferences.edit();

//        switchLocal.setOnCheckedChangeListener((buttonView, isChecked) -> {
//            editor.putBoolean(KEY_LOCAL_STORAGE, isChecked).apply();
//        });
//
//        switchServer.setOnCheckedChangeListener((buttonView, isChecked) -> {
//            editor.putBoolean(KEY_AUTO_SEND, isChecked).apply();
//        });
//
//        //Adicionar listeners para os checkboxes aqui
//        checkBuraco.setOnCheckedChangeListener((buttonView, isChecked) -> {
//            editor.putBoolean(KEY_BURACO, isChecked).apply();
//        });
//
//        checkAgressiva.setOnCheckedChangeListener((buttonView, isChecked) -> {
//            editor.putBoolean(KEY_AGRESsiva, isChecked).apply();
//        });
//
//        checkLomba.setOnCheckedChangeListener((buttonView, isChecked) -> {
//            editor.putBoolean(KEY_LOMBA, isChecked).apply();
//        });

        //Listener de calibração
        btnCalibrate.setOnClickListener(v -> showPreCalibrationDialog());
    }

    // 1. MOSTRAR O DIÁLOGO DE INSTRUÇÃO
    private void showPreCalibrationDialog() {
        new AlertDialog.Builder(getContext())
                .setTitle("Calibrar Sensores")
                .setMessage("Pouse o telemóvel numa superfície plana e mantenha-o imóvel.")
                .setPositiveButton("Iniciar Calibração", (dialog, which) -> {
                    // Quando clica em "Iniciar", começa o processo real
                    startCalibrationProcess();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // 2. MOSTRAR "A CALIBRAR" E EXECUTAR
    private void startCalibrationProcess() {
        // Criar um diálogo que não pode ser cancelado enquanto calibra
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("A Calibrar...");
        builder.setMessage("Por favor aguarde, não toque no telemóvel.");
        builder.setCancelable(false); // Importante: impede fechar clicando fora
        progressDialog = builder.create();
        progressDialog.show();

        // Iniciar o SensorCalibrator
        SensorCalibrator calibrator = new SensorCalibrator(requireContext(), new SensorCalibrator.CalibrationCallback() {
            @Override
            public void onCalibrationComplete() {
                // 3. FECHAR "A CALIBRAR" E MOSTRAR "CONCLUÍDO"
                if (progressDialog != null && progressDialog.isShowing()) {
                    progressDialog.dismiss();
                }
                showCompletionDialog(true, null);
            }

            @Override
            public void onCalibrationFailed(String error) {
                if (progressDialog != null && progressDialog.isShowing()) {
                    progressDialog.dismiss();
                }
                showCompletionDialog(false, error);
            }
        });

        calibrator.startCalibration();
    }

    // 3. DIÁLOGO FINAL
    private void showCompletionDialog(boolean success, String errorMsg) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        if (success) {
            builder.setTitle("Sucesso");
            builder.setMessage("Calibração Concluída!");
            builder.setIcon(android.R.drawable.ic_dialog_info);
        } else {
            builder.setTitle("Erro");
            builder.setMessage("Falha: " + errorMsg);
            builder.setIcon(android.R.drawable.ic_dialog_alert);
        }
        builder.setPositiveButton("OK", null);
        builder.show();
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