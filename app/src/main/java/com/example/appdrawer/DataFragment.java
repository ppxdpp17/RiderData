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

import java.util.ArrayList;
import java.util.List;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import java.io.File;
import java.util.Locale;

import androidx.lifecycle.ViewModelProvider;


public class DataFragment extends Fragment {

    private String sessionPath;
    private File sessionDir;
    private TextView tvSessionSummary;
    private Button btnSend, btnDiscard;
    private CheckBox checkSendVideo, checkSendCsv;
    private MainViewModel mainViewModel;


    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        //Receber o caminho da pasta enviado pelo MapFragment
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

        mainViewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        //Conexão com o UI
        tvSessionSummary = view.findViewById(R.id.tvSessionSummary);
        btnSend = view.findViewById(R.id.btnSend);
        btnDiscard = view.findViewById(R.id.btnDiscard);
        checkSendVideo = view.findViewById(R.id.checkSendVideo);
        checkSendCsv = view.findViewById(R.id.checkSendCsv);

        analyzeSessionData();
        setupButtons();
    }

    //Análise dos dados obtidos durante a sessão
    private void analyzeSessionData() {
        if (sessionDir == null || !sessionDir.exists()) {
            tvSessionSummary.setText("Erro: Pasta da sessão não encontrada.");
            return;
        }

        File[] files = sessionDir.listFiles();
        if (files == null) {
            tvSessionSummary.setText("Erro: Não foi possível ler os ficheiros da sessão.");
            return;
        }

        long totalSize = 0;
        boolean hasVideo = false;
        boolean hasCsv = false;

        for (File file : files) {
            totalSize += file.length();
            if (file.getName().endsWith(".mp4")) {
                hasVideo = true;
            }
            if (file.getName().endsWith(".csv")) {
                hasCsv = true;
            }
        }

        //Formatar o tamanho para MB
        double sizeInMB = totalSize / (1024.0 * 1024.0);

        StringBuilder summary = new StringBuilder();
        summary.append(String.format(Locale.getDefault(), "Tamanho Total: %.2f MB\n", sizeInMB));   //Tamanho do ficheiro gerado
        summary.append("Vídeo gravado: ").append(hasVideo ? "Sim" : "Não").append("\n");    //Tem vídeo s/n
        summary.append("Dados (CSV) gravados: ").append(hasCsv ? "Sim" : "Não");

        tvSessionSummary.setText(summary.toString());

        //Pré-selecionar os checkboxes
        checkSendVideo.setChecked(hasVideo);
        checkSendCsv.setChecked(hasCsv);
    }

    private void setupButtons() {
        btnDiscard.setOnClickListener(v -> {
            SharedPreferences prefs = requireActivity().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE);
            boolean isLocalSavingEnabled = prefs.getBoolean(SettingsFragment.KEY_LOCAL_STORAGE, true);
            if (!isLocalSavingEnabled) {
                deleteDirectory(sessionDir);
                Toast.makeText(getContext(), "Sessão descartada", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getContext(), "Sessão guardada localmente", Toast.LENGTH_SHORT).show();
            }
            NavHostFragment.findNavController(this).popBackStack();
        });

        btnSend.setOnClickListener(v -> {
            //Apenas diz ao ViewModel para fazer o upload
            mainViewModel.uploadSessionFiles(sessionDir, checkSendCsv.isChecked(), checkSendVideo.isChecked());

            NavHostFragment.findNavController(this).popBackStack();
        });
    }

    //Método a ser chamado quando o upload termina
    private void onUploadComplete() {
        SharedPreferences prefs = requireActivity().getSharedPreferences(SettingsFragment.PREFS_NAME, Context.MODE_PRIVATE);
        boolean isLocalSavingEnabled = prefs.getBoolean(SettingsFragment.KEY_LOCAL_STORAGE, true);

        if (!isLocalSavingEnabled) {
            deleteDirectory(sessionDir);
        }

        NavHostFragment.findNavController(DataFragment.this).popBackStack();
    }

    //Método auxiliar para apagar uma diretoria recursivamente
    private boolean deleteDirectory(File dir) {
        if (dir != null && dir.isDirectory()) {
            String[] children = dir.list();
            for (int i = 0; i < children.length; i++) {
                boolean success = deleteDirectory(new File(dir, children[i]));
                if (!success) {
                    return false;
                }
            }
            return dir.delete();
        } else if(dir!= null && dir.isFile()) {
            return dir.delete();
        } else {
            return false;
        }
    }
}