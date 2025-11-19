package com.example.appdrawer;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import java.io.File;
import java.util.Locale;

public class DataFragment extends Fragment {

    private String sessionPath;
    private File sessionDir;
    private TextView tvSessionSummary;
    private Button btnSave, btnDiscard; // Renomeado btnSend para btnSave
    // Removemos os CheckBoxes e o MainViewModel (já não precisamos dele para uploads aqui)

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
        btnSave = view.findViewById(R.id.btnSave); // Certifique-se que mudou o ID no XML para btnSave
        btnDiscard = view.findViewById(R.id.btnDiscard);

        analyzeSessionData();
        setupButtons();
    }

    private void analyzeSessionData() {
        if (sessionDir == null || !sessionDir.exists()) {
            tvSessionSummary.setText("Erro: Pasta da sessão não encontrada.");
            btnSave.setEnabled(false); // Impede guardar se não houver nada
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
        summary.append("Sessão Finalizada\n\n");
        summary.append(String.format(Locale.getDefault(), "Tamanho Total: %.2f MB\n", sizeInMB));
        summary.append("Vídeo: ").append(hasVideo ? "Sim" : "Não").append("\n");
        summary.append("Dados (CSV): ").append(hasCsv ? "Sim" : "Não");

        tvSessionSummary.setText(summary.toString());
    }

    private void setupButtons() {

        // --- LÓGICA DO BOTÃO DESCARTAR ---
        btnDiscard.setOnClickListener(v -> {
            // 1. Apagar a pasta e os ficheiros
            boolean deleted = deleteDirectory(sessionDir);

            if (deleted) {
                Toast.makeText(getContext(), "Sessão descartada.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getContext(), "Erro ao apagar alguns ficheiros.", Toast.LENGTH_SHORT).show();
            }

            // 2. Voltar ao Mapa
            NavHostFragment.findNavController(this).popBackStack();
        });

        // --- LÓGICA DO BOTÃO GUARDAR ---
        btnSave.setOnClickListener(v -> {
            // Os ficheiros JÁ estão lá. Não precisamos de fazer nada.
            // Apenas avisamos o utilizador e saímos.

            Toast.makeText(getContext(), "Sessão guardada no telemóvel.", Toast.LENGTH_SHORT).show();

            // Voltar ao Mapa
            NavHostFragment.findNavController(this).popBackStack();
        });
    }

    // Método auxiliar para apagar pasta recursivamente
    private boolean deleteDirectory(File dir) {
        if (dir != null && dir.isDirectory()) {
            String[] children = dir.list();
            if (children != null) {
                for (String child : children) {
                    boolean success = deleteDirectory(new File(dir, child));
                    if (!success) {
                        return false;
                    }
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