package com.example.appdrawer;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import java.io.File;
import java.util.Locale;

public class DataFragment extends Fragment {

    private String sessionPath;
    private File sessionDir;
    private TextView tvSessionSummary;

    // Componentes UI
    private Button btnSave, btnDiscard;
    private CheckBox checkSendVideo, checkSendCsv;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            sessionPath = DataFragmentArgs.fromBundle(getArguments()).getSessionPath();
            sessionDir = new File(sessionPath);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_data, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Ligar UI
        tvSessionSummary = view.findViewById(R.id.tvSessionSummary);
        btnSave = view.findViewById(R.id.btnSave);
        btnDiscard = view.findViewById(R.id.btnDiscard);
        checkSendVideo = view.findViewById(R.id.checkSendVideo);
        checkSendCsv = view.findViewById(R.id.checkSendCsv);

        analyzeSessionData();
        setupButtons();
    }

    private void analyzeSessionData() {
        if (sessionDir == null || !sessionDir.exists()) {
            tvSessionSummary.setText("Erro: Pasta da sessão não encontrada.");
            disableControls();
            return;
        }

        File[] files = sessionDir.listFiles();
        if (files == null) {
            tvSessionSummary.setText("Erro: Não foi possível ler os ficheiros.");
            return;
        }

        long totalSize = 0;
        boolean hasVideo = false;
        boolean hasCsv = false;

        for (File file : files) {
            totalSize += file.length();
            if (file.getName().endsWith(".mp4")) hasVideo = true;
            if (file.getName().endsWith(".csv")) hasCsv = true;
        }

        double sizeInMB = totalSize / (1024.0 * 1024.0);

        StringBuilder summary = new StringBuilder();
        summary.append(String.format(Locale.getDefault(), "Tamanho Total: %.2f MB\n", sizeInMB));
        summary.append("Vídeo: ").append(hasVideo ? "Sim" : "Não").append("\n");
        summary.append("Dados (CSV): ").append(hasCsv ? "Sim" : "Não");

        tvSessionSummary.setText(summary.toString());

        // --- SOLUÇÃO PARTE 1: MARCAR POR DEFEITO ---

        // 1. Habilita a checkbox apenas se o ficheiro existir
        checkSendVideo.setEnabled(hasVideo);
        checkSendCsv.setEnabled(hasCsv);

        // 2. Marca a checkbox (Checked = true) se o ficheiro existir
        checkSendVideo.setChecked(hasVideo);
        checkSendCsv.setChecked(hasCsv);

        // Se o ficheiro não existir, garantimos que não está marcado
        if (!hasVideo) checkSendVideo.setChecked(false);
        if (!hasCsv) checkSendCsv.setChecked(false);
    }

    private void setupButtons() {

        // --- LÓGICA DO BOTÃO DESCARTAR ---
        btnDiscard.setOnClickListener(v -> {
            // Apaga tudo (pasta inteira)
            deleteDirectory(sessionDir);
            Toast.makeText(getContext(), "Sessão descartada.", Toast.LENGTH_SHORT).show();
            NavHostFragment.findNavController(this).popBackStack();
        });

        // --- LÓGICA DO BOTÃO GUARDAR (SOLUÇÃO PARTE 2) ---
        btnSave.setOnClickListener(v -> {
            if (sessionDir != null && sessionDir.exists()) {
                File[] files = sessionDir.listFiles();

                boolean keepVideo = checkSendVideo.isChecked();
                boolean keepCsv = checkSendCsv.isChecked();

                if (files != null) {
                    for (File file : files) {
                        // Se for vídeo E o user NÃO quis guardar vídeo -> APAGAR
                        if (file.getName().endsWith(".mp4") && !keepVideo) {
                            file.delete();
                        }
                        // Se for CSV E o user NÃO quis guardar CSV -> APAGAR
                        if (file.getName().endsWith(".csv") && !keepCsv) {
                            file.delete();
                        }
                    }
                }

                // Verificação extra: Se o utilizador desmarcou tudo, apagamos a pasta vazia?
                // (Opcional: Se quiser manter a pasta mesmo vazia, remova este bloco)
                if (sessionDir.list() != null && sessionDir.list().length == 0) {
                    sessionDir.delete();
                    Toast.makeText(getContext(), "Nada selecionado. Sessão apagada.", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(getContext(), "Seleção guardada localmente.", Toast.LENGTH_SHORT).show();
                }
            }

            NavHostFragment.findNavController(this).popBackStack();
        });
    }

    private void disableControls() {
        checkSendVideo.setEnabled(false);
        checkSendCsv.setEnabled(false);
        btnSave.setEnabled(false);
    }

    private boolean deleteDirectory(File dir) {
        if (dir != null && dir.isDirectory()) {
            String[] children = dir.list();
            if (children != null) {
                for (String child : children) {
                    boolean success = deleteDirectory(new File(dir, child));
                    if (!success) return false;
                }
            }
            return dir.delete();
        } else if (dir != null && dir.isFile()) {
            return dir.delete();
        } else {
            return false;
        }
    }
}