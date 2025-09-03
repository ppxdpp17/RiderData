package com.example.appdrawer;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

import androidx.lifecycle.ViewModelProvider;
import android.location.Location;

public class SensorsFragment extends Fragment implements SensorHandler.SensorDataListener {

    //Partilha de dados do GPS
    private MainViewModel mainViewModel;

    //UI Components
    private TextView tvAccelData, tvGyroData, tvAhrsData, tvGpsData;
    private SwitchMaterial switchAccel, switchGyro, switchAhrs, switchGps;
    private LineChart chartAccel, chartGyro, chartAhrs;
    private CheckBox checkShowAccelChart, checkShowGyroChart, checkShowAhrsChart;

    //Logic Handlers
    private SensorHandler sensorHandler;

    //Iniciar aqui o FileHandler e GPSHandler
    private SharedPreferences sharedPreferences;

    //Chaves para os gráficos
    public static final String KEY_SHOW_ACCEL_CHART = "show_accel_chart";
    public static final String KEY_SHOW_GYRO_CHART = "show_gyro_chart";
    public static final String KEY_SHOW_AHRS_CHART = "show_ahrs_chart";

    private final DecimalFormat df = new DecimalFormat("#.###########"); //Casas decimais
    private final DecimalFormat dfSpeed = new DecimalFormat("#.##");    //Casas decimais (específico para a velocidade


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_sensors, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        //Obter a instância partilhada do ViewModel
        mainViewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        //Inicializar SharedPreferences
        sharedPreferences = requireActivity().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE);

        //Criar o FileHandler
        FileHandler fileHandler = FileHandler.getInstance(requireContext());

        //Inicializar o SensorHandler
        sensorHandler = new SensorHandler(requireContext(), fileHandler, this);

        initViews(view);
        setupCharts();
        setupSwitchListeners();

        //Atualizações de GPS
        mainViewModel.getLocationData().observe(getViewLifecycleOwner(), location -> {
            if (location != null) {
                updateGpsUI(location);
            }
        });
    }

    //Método para atualizar a UI do GPS
    private void updateGpsUI(Location location) {
        float speedKmh = location.getSpeed() * 3.6f;
        String text = "Lat: " + df.format(location.getLatitude()) +
                "\nLon: " + df.format(location.getLongitude()) +
                "\nVel: " + dfSpeed.format(speedKmh);
        tvGpsData.setText(text);
    }

    @Override
    public void onResume() {
        super.onResume();
        //Carregar as definições e registar os sensores necessários quando o ecrã fica visível
        loadAndApplySettings();
    }

    @Override
    public void onPause() {
        super.onPause();
        //Desregistar todos os sensores quando o ecrã não está visível
        sensorHandler.unregisterAll();
    }

    private void initViews(View view) {
        tvAccelData = view.findViewById(R.id.tvAccelData);
        tvGyroData = view.findViewById(R.id.tvGyroData);
        tvAhrsData = view.findViewById(R.id.tvAhrsData);
        tvGpsData = view.findViewById(R.id.tvGpsData);
        switchAccel = view.findViewById(R.id.switchAccel);
        switchGyro = view.findViewById(R.id.switchGyro);
        switchAhrs = view.findViewById(R.id.switchAhrs);
        switchGps = view.findViewById(R.id.switchGps);
        chartAccel = view.findViewById(R.id.chartAccel);
        chartGyro = view.findViewById(R.id.chartGyro);
        chartAhrs = view.findViewById(R.id.chartAhrs);
        checkShowAccelChart = view.findViewById(R.id.checkShowAccelChart);
        checkShowGyroChart = view.findViewById(R.id.checkShowGyroChart);
        checkShowAhrsChart = view.findViewById(R.id.checkShowAhrsChart);
    }

    private void setupCharts() {
        // Configuração do gráfico do Acelerómetro
        setupSingleChart(chartAccel, "Acelerómetro",
                createDataSet("Accel X", Color.RED),
                createDataSet("Accel Y", Color.GREEN),
                createDataSet("Accel Z", Color.BLUE)
        );

        // Configuração do gráfico do Giroscópio
        setupSingleChart(chartGyro, "Giroscópio",
                createDataSet("Gyro X", Color.RED),
                createDataSet("Gyro Y", Color.GREEN),
                createDataSet("Gyro Z", Color.BLUE)
        );

        // Configuração do gráfico do AHRS
        setupSingleChart(chartAhrs, "AHRS",
                createDataSet("Pitch", Color.RED),
                createDataSet("Roll", Color.GREEN),
                createDataSet("Yaw", Color.BLUE)
        );
    }

    // Método auxiliar para configurar um único gráfico
    private void setupSingleChart(LineChart chart, String descriptionText, LineDataSet... dataSets) {
        chart.setTouchEnabled(true);
        chart.setPinchZoom(true);
        Description desc = new Description();
        desc.setText(descriptionText);
        desc.setTextColor(Color.WHITE);
        chart.setDescription(desc);
        chart.getAxisLeft().setTextColor(Color.WHITE);
        chart.getAxisRight().setTextColor(Color.WHITE);
        chart.getXAxis().setTextColor(Color.WHITE);
        chart.getLegend().setTextColor(Color.WHITE);
        chart.setBackgroundColor(Color.TRANSPARENT); // Fundo transparente para combinar com o card

        List<ILineDataSet> iDataSets = new ArrayList<>();
        for (LineDataSet set : dataSets) {
            set.setAxisDependency(chart.getAxisLeft().getAxisDependency());
            set.setDrawCircles(false);
            set.setLineWidth(2f);
            set.setDrawValues(false);
            iDataSets.add(set);
        }

        LineData data = new LineData(iDataSets);
        chart.setData(data);
        chart.invalidate();
    }

    private LineDataSet createDataSet(String label, int color) {
        LineDataSet set = new LineDataSet(null, label);
        set.setColor(color);
        set.setDrawCircles(false);
        set.setLineWidth(2f);
        set.setDrawValues(false);
        return set;
    }

    private void loadAndApplySettings() {
        //Carrega o estado guardado para os switches
        switchAccel.setChecked(sharedPreferences.getBoolean("sensor_accel_enabled", true));
        switchGyro.setChecked(sharedPreferences.getBoolean("sensor_gyro_enabled", true));
        switchAhrs.setChecked(sharedPreferences.getBoolean("sensor_ahrs_enabled", true));
        switchGps.setChecked(sharedPreferences.getBoolean("sensor_gps_enabled", true));

        //Ler as frequências guardadas a partir do ecrã de Definições
        //(Usa 50Hz como valor padrão se nada estiver guardado)
        int accelFreq = (int) sharedPreferences.getFloat(SettingsFragment.KEY_ACCEL_FREQ, 50.0f);
        int gyroFreq = (int) sharedPreferences.getFloat(SettingsFragment.KEY_GYRO_FREQ, 50.0f);
        int ahrsFreq = (int) sharedPreferences.getFloat(SettingsFragment.KEY_AHRS_FREQ, 50.0f);

        //Registar os sensores (se estiverem ativos), passando a frequência lida
        if (switchAccel.isChecked()) {
            sensorHandler.registerAccelerometer(accelFreq);
        }
        if (switchGyro.isChecked()) {
            sensorHandler.registerGyroscope(gyroFreq);
        }
        if (switchAhrs.isChecked()) {
            sensorHandler.registerAhrs(ahrsFreq);
        }

        //Carregar o estado de visibilidade dos gráficos (padrão: visível)
        boolean showAccel = sharedPreferences.getBoolean(KEY_SHOW_ACCEL_CHART, true);
        checkShowAccelChart.setChecked(showAccel);
        chartAccel.setVisibility(showAccel ? View.VISIBLE : View.GONE);

        boolean showGyro = sharedPreferences.getBoolean(KEY_SHOW_GYRO_CHART, true);
        checkShowGyroChart.setChecked(showGyro);
        chartGyro.setVisibility(showGyro ? View.VISIBLE : View.GONE);

        boolean showAhrs = sharedPreferences.getBoolean(KEY_SHOW_AHRS_CHART, true);
        checkShowAhrsChart.setChecked(showAhrs);
        chartAhrs.setVisibility(showAhrs ? View.VISIBLE : View.GONE);

        //Adicionar Lógica para o GPS aqui
    }

    private void setupSwitchListeners() {
        SharedPreferences.Editor editor = sharedPreferences.edit();

        switchAccel.setOnCheckedChangeListener((buttonView, isChecked) -> {
            editor.putBoolean("sensor_accel_enabled", isChecked).apply();
            if (isChecked) {
                int freq = (int) sharedPreferences.getFloat(SettingsFragment.KEY_ACCEL_FREQ, 50.0f);
                sensorHandler.registerAccelerometer(freq);
            } else {
                sensorHandler.unregisterAccelerometer();
            }
        });

        switchGyro.setOnCheckedChangeListener((buttonView, isChecked) -> {
            editor.putBoolean("sensor_gyro_enabled", isChecked).apply();
            if (isChecked) {
                int freq = (int) sharedPreferences.getFloat(SettingsFragment.KEY_GYRO_FREQ, 50.0f);
                sensorHandler.registerGyroscope(freq);
            } else {
                sensorHandler.unregisterGyroscope();
            }
        });

        switchAhrs.setOnCheckedChangeListener((buttonView, isChecked) -> {
            editor.putBoolean("sensor_ahrs_enabled", isChecked).apply();
            if (isChecked) {
                int freq = (int) sharedPreferences.getFloat(SettingsFragment.KEY_AHRS_FREQ, 50.0f);
                sensorHandler.registerAhrs(freq);
            } else {
                sensorHandler.unregisterAhrs();
            }
        });

        // Listener para o switch do GPS



        checkShowAccelChart.setOnCheckedChangeListener((buttonView, isChecked) -> {
            editor.putBoolean(KEY_SHOW_ACCEL_CHART, isChecked).apply();
            chartAccel.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });

        checkShowGyroChart.setOnCheckedChangeListener((buttonView, isChecked) -> {
            editor.putBoolean(KEY_SHOW_GYRO_CHART, isChecked).apply();
            chartGyro.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });

        checkShowAhrsChart.setOnCheckedChangeListener((buttonView, isChecked) -> {
            editor.putBoolean(KEY_SHOW_AHRS_CHART, isChecked).apply();
            chartAhrs.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });
    }

    private long startTimeAccel = 0;
    private long startTimeGyro = 0;
    private long startTimeAhrs = 0;

    //Implementação dos métodos do callback. Aqui a UI é atualizada
    @Override
    public void onAccelerometerData(float x, float y, float z) {
        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                String text = "X: " + df.format(x) + "\nY: " + df.format(y) + "\nZ: " + df.format(z);
                tvAccelData.setText(text);

                LineData data = chartAccel.getData();
                if (data != null && data.getDataSetByIndex(0) != null) {
                    if (startTimeAccel == 0) startTimeAccel = System.currentTimeMillis();
                    float time = (System.currentTimeMillis() - startTimeAccel) / 1000.0f;

                    data.addEntry(new Entry(time, x), 0); //0 = Accel X dataset
                    data.addEntry(new Entry(time, y), 1); //1 = Accel Y dataset
                    data.addEntry(new Entry(time, z), 2); //2 = Accel Z dataset
                    data.notifyDataChanged();
                    chartAccel.notifyDataSetChanged();
                    chartAccel.setVisibleXRangeMaximum(10); //Mostra uma janela de 10 segundos
                    chartAccel.moveViewToX(data.getEntryCount()); //Move o gráfico para a direita
                }
            });
        }
    }

    @Override
    public void onGyroscopeData(float x, float y, float z) {
        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                String text = "X: " + df.format(x) + "\nY: " + df.format(y) + "\nZ: " + df.format(z);
                tvGyroData.setText(text);

                LineData data = chartGyro.getData();
                if (data != null && data.getDataSetByIndex(0) != null) {
                    if (startTimeGyro == 0) startTimeGyro = System.currentTimeMillis(); // Re-inicia o tempo para este gráfico
                    float time = (System.currentTimeMillis() - startTimeGyro) / 1000.0f;

                    data.addEntry(new Entry(time, x), 0);
                    data.addEntry(new Entry(time, y), 1);
                    data.addEntry(new Entry(time, z), 2);
                    data.notifyDataChanged();
                    chartGyro.notifyDataSetChanged();
                    chartGyro.setVisibleXRangeMaximum(10);
                    chartGyro.moveViewToX(data.getEntryCount());
                }
            });
        }
    }

    @Override
    public void onAhrsData(float pitch, float roll, float yaw) {
        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                String text = "Pitch: " + df.format(pitch) + "\nRoll: " + df.format(roll) + "\nYaw: " + df.format(yaw);
                tvAhrsData.setText(text);

                LineData data = chartAhrs.getData();
                if (data != null && data.getDataSetByIndex(0) != null) {
                    if (startTimeAhrs == 0) startTimeAhrs = System.currentTimeMillis(); // Re-inicia o tempo para este gráfico
                    float time = (System.currentTimeMillis() - startTimeAhrs) / 1000.0f;

                    data.addEntry(new Entry(time, pitch), 0);
                    data.addEntry(new Entry(time, roll), 1);
                    data.addEntry(new Entry(time, yaw), 2);
                    data.notifyDataChanged();
                    chartAhrs.notifyDataSetChanged();
                    chartAhrs.setVisibleXRangeMaximum(10);
                    chartAhrs.moveViewToX(data.getEntryCount());
                }
            });
        }
    }
}