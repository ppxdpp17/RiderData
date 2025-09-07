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

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.github.mikephil.charting.charts.LineChart;

public class SensorsFragment extends Fragment {

    //Viewmodel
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

    private final DecimalFormat df = new DecimalFormat("#.###########"); //Casas decimais
    private final DecimalFormat dfSpeed = new DecimalFormat("#.##");    //Casas decimais (específico para a velocidade)


    //Throttling
    // Aumentar a frequência da UI para ~60 FPS (1000ms / 16ms ≈ 60)
    private static final long UI_UPDATE_INTERVAL_MS = 16;
    //Um cronómetro para cada gráfico
    private long lastAccelChartUpdate = 0;
    private long lastGyroChartUpdate = 0;
    private long lastAhrsChartUpdate = 0;
    private long startTime = 0;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_sensors, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mainViewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        initViews(view);
        setupCharts();
        loadSettingsAndObserveData();
        setupSwitchListeners();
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
        //Configuração do gráfico do Acelerómetro
        setupSingleChart(chartAccel, "Acelerómetro",
                createDataSet("Accel X", Color.RED),
                createDataSet("Accel Y", Color.GREEN),
                createDataSet("Accel Z", Color.BLUE)
        );

        //Configuração do gráfico do Giroscópio
        setupSingleChart(chartGyro, "Giroscópio",
                createDataSet("Gyro X", Color.RED),
                createDataSet("Gyro Y", Color.GREEN),
                createDataSet("Gyro Z", Color.BLUE)
        );

        //Configuração do gráfico do AHRS
        setupSingleChart(chartAhrs, "AHRS",
                createDataSet("Pitch", Color.RED),
                createDataSet("Roll", Color.GREEN),
                createDataSet("Yaw", Color.BLUE)
        );
    }

    //Método auxiliar para configurar um único gráfico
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
        chart.setBackgroundColor(Color.TRANSPARENT);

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

    private void loadSettingsAndObserveData() {
        SharedPreferences prefs = requireActivity().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE);

        // Carrega o estado dos switches e aplica-os
        switchAccel.setChecked(prefs.getBoolean("sensor_accel_enabled", true));
        switchGyro.setChecked(prefs.getBoolean("sensor_gyro_enabled", true));
        switchAhrs.setChecked(prefs.getBoolean("sensor_ahrs_enabled", true));
        switchGps.setChecked(prefs.getBoolean("sensor_gps_enabled", true));

        // Diz ao ViewModel para ativar os sensores com base nas preferências
        mainViewModel.toggleAccelerometer(switchAccel.isChecked());
        mainViewModel.toggleGyroscope(switchGyro.isChecked());
        mainViewModel.toggleAhrs(switchAhrs.isChecked());

        // Começa a observar os dados vindos do ViewModel
        mainViewModel.accelData.observe(getViewLifecycleOwner(), data -> updateAccelUI(data[0], data[1], data[2]));
        mainViewModel.gyroData.observe(getViewLifecycleOwner(), data -> updateGyroUI(data[0], data[1], data[2]));
        mainViewModel.ahrsData.observe(getViewLifecycleOwner(), data -> updateAhrsUI(data[0], data[1], data[2]));
        mainViewModel.locationData.observe(getViewLifecycleOwner(), this::updateGpsUI);


        boolean showAccel = prefs.getBoolean(SettingsFragment.KEY_SHOW_ACCEL_CHART, true);
        checkShowAccelChart.setChecked(showAccel);
        chartAccel.setVisibility(showAccel ? View.VISIBLE : View.GONE);

        boolean showGyro = prefs.getBoolean(SettingsFragment.KEY_SHOW_GYRO_CHART, true);
        checkShowGyroChart.setChecked(showGyro);
        chartGyro.setVisibility(showGyro ? View.VISIBLE : View.GONE);

        boolean showAhrs = prefs.getBoolean(SettingsFragment.KEY_SHOW_AHRS_CHART, true);
        checkShowAhrsChart.setChecked(showAhrs);
        chartAhrs.setVisibility(showAhrs ? View.VISIBLE : View.GONE);
    }

    private LineDataSet createDataSet(String label, int color) {
        LineDataSet set = new LineDataSet(null, label);
        set.setColor(color);
        set.setDrawCircles(false);
        set.setLineWidth(2f);
        set.setDrawValues(false);
        return set;
    }

    private void setupSwitchListeners() {
        // Os listeners agora apenas dizem ao ViewModel o que fazer
        switchAccel.setOnCheckedChangeListener((buttonView, isChecked) -> mainViewModel.toggleAccelerometer(isChecked));
        switchGyro.setOnCheckedChangeListener((buttonView, isChecked) -> mainViewModel.toggleGyroscope(isChecked));
        switchAhrs.setOnCheckedChangeListener((buttonView, isChecked) -> mainViewModel.toggleAhrs(isChecked));
        //switchGps.setOnCheckedChangeListener((buttonView, isChecked) -> mainViewModel.toggleGps(isChecked));

        SharedPreferences.Editor editor = requireActivity().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE).edit();

        // Adicione estes listeners para os checkboxes de visibilidade
        checkShowAccelChart.setOnCheckedChangeListener((buttonView, isChecked) -> {
            editor.putBoolean(SettingsFragment.KEY_SHOW_ACCEL_CHART, isChecked).apply();
            chartAccel.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });

        checkShowGyroChart.setOnCheckedChangeListener((buttonView, isChecked) -> {
            editor.putBoolean(SettingsFragment.KEY_SHOW_GYRO_CHART, isChecked).apply();
            chartGyro.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });

        checkShowAhrsChart.setOnCheckedChangeListener((buttonView, isChecked) -> {
            editor.putBoolean(SettingsFragment.KEY_SHOW_AHRS_CHART, isChecked).apply();
            chartAhrs.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });    }

    private void updateAccelUI(float x, float y, float z) {
        String text = "X: " + df.format(x) + "\nY: " + df.format(y) + "\nZ: " + df.format(z);
        tvAccelData.setText(text);

        long now = System.currentTimeMillis();
        if (now - lastAccelChartUpdate < UI_UPDATE_INTERVAL_MS) {
            return; // Ignora se a atualização for demasiado rápida
        }
        lastAccelChartUpdate = now;
        updateChart(chartAccel, x, y, z);
    }

    private void updateGyroUI(float x, float y, float z) {
        String text = "X: " + df.format(x) + "\nY: " + df.format(y) + "\nZ: " + df.format(z);
        tvGyroData.setText(text);

        long now = System.currentTimeMillis();
        if (now - lastGyroChartUpdate < UI_UPDATE_INTERVAL_MS) {
            return;
        }
        lastGyroChartUpdate = now;
        updateChart(chartGyro, x, y, z);
    }

    private void updateAhrsUI(float pitch, float roll, float yaw) {
        String text = "Pitch: " + df.format(pitch) + "\nRoll: " + df.format(roll) + "\nYaw: " + df.format(yaw);
        tvAhrsData.setText(text);

        long now = System.currentTimeMillis();
        if (now - lastAhrsChartUpdate < UI_UPDATE_INTERVAL_MS) {
            return;
        }
        lastAhrsChartUpdate = now;
        updateChart(chartAhrs, pitch, roll, yaw);
    }

    private void updateGpsUI(Location location) {
        if (getActivity() == null || location == null) return;

        float speedKmh = location.getSpeed() * 3.6f;
        String text = "Lat: " + df.format(location.getLatitude()) +
                "\nLon: " + df.format(location.getLongitude()) +
                "\nVel: " + dfSpeed.format(speedKmh);
        tvGpsData.setText(text);
    }

    private void updateChart(LineChart chart, float val1, float val2, float val3) {
        LineData data = chart.getData();
        if (data != null) {
            if (startTime == 0) startTime = System.currentTimeMillis();
            float time = (System.currentTimeMillis() - startTime) / 1000.0f;

            data.addEntry(new Entry(time, val1), 0);
            data.addEntry(new Entry(time, val2), 1);
            data.addEntry(new Entry(time, val3), 2);

            data.notifyDataChanged();
            chart.notifyDataSetChanged();
            chart.setVisibleXRangeMaximum(10);
            chart.moveViewToX(data.getEntryCount());
        }
    }
}