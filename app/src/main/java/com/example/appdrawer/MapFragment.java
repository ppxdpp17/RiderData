package com.example.appdrawer;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Environment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavDirections;
import androidx.navigation.fragment.NavHostFragment;

import com.example.appdrawer.MapFragmentDirections;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.osmdroid.api.IMapController;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// O Fragment JÁ NÃO PRECISA de implementar OnMapReadyCallback
public class MapFragment extends Fragment implements GPSHandler.GPSDataListener {

    // Map & UI
    private MapView mapView;
    private IMapController mapController;
    private MyLocationNewOverlay myLocationOverlay;
    private TextView tvSpeed;
    private FloatingActionButton fabRecord;
    private PreviewView previewView;

    // Handlers
    private GPSHandler gpsHandler;
    private VideoHandler videoHandler;
    private FileHandler fileHandler;

    // State
    private boolean isRecording = false;
    private File currentSessionDir;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvSpeed = view.findViewById(R.id.tvSpeed);
        fabRecord = view.findViewById(R.id.fab_record);
        previewView = view.findViewById(R.id.previewViewMap);
        mapView = view.findViewById(R.id.map_view);

        // Configurar o Mapa OSMDroid
        setupMap();

        // Iniciar Handlers
        fileHandler = new FileHandler(requireContext());
        gpsHandler = new GPSHandler(requireContext(), fileHandler, this);
        videoHandler = new VideoHandler(requireContext(), this, previewView);

        setupRecordButton();
    }

    private void setupMap() {
        // Define a fonte dos "azulejos" do mapa
        mapView.setTileSource(TileSourceFactory.MAPNIK);

        // Ativa controlos de zoom e multi-touch
        mapView.setMultiTouchControls(true);
        mapController = mapView.getController();
        mapController.setZoom(18.0); // Nível de zoom inicial

        // Adiciona a camada de localização do utilizador
        myLocationOverlay = new MyLocationNewOverlay(new GpsMyLocationProvider(requireContext()), mapView);
        myLocationOverlay.enableMyLocation();
        myLocationOverlay.enableFollowLocation(); // Faz o mapa seguir o utilizador
        mapView.getOverlays().add(myLocationOverlay);
    }

    @Override
    public void onResume() {
        super.onResume();
        mapView.onResume(); // Essencial para o OSMDroid
        gpsHandler.startLocationUpdates();
    }

    @Override
    public void onPause() {
        super.onPause();
        mapView.onPause(); // Essencial para o OSMDroid
        gpsHandler.stopLocationUpdates();
    }

    @Override
    public void onLocationUpdate(Location location) {
        // Atualizar Velocidade
        float speedKmh = location.getSpeed() * 3.6f;
        tvSpeed.setText(String.format(Locale.getDefault(), "%.0f", speedKmh));

        // O mapa atualiza-se sozinho graças a myLocationOverlay.enableFollowLocation()
        // Mas se quisermos centrar manualmente, faríamos:
        // GeoPoint userLocation = new GeoPoint(location.getLatitude(), location.getLongitude());
        // mapController.animateTo(userLocation);
    }

    // Os métodos setupRecordButton, startRecording, stopRecording e createSessionDirectory
    // permanecem EXATAMENTE IGUAIS aos da versão do Google Maps.
    // Pode simplesmente copiá-los da resposta anterior ou deixá-los como estão se já os tiver.

    private void setupRecordButton() {
        fabRecord.setOnClickListener(v -> {
            if (!isRecording) {
                startRecording();
            } else {
                stopRecording();
            }
        });
    }

    private void startRecording() {
        currentSessionDir = createSessionDirectory();
        if (currentSessionDir != null) {
            try {
                fileHandler.startFileRecording(currentSessionDir);
                videoHandler.startVideoRecording(currentSessionDir);
                isRecording = true;
                fabRecord.setImageResource(R.drawable.outline_autostop_24); // Mudar para ícone de parar
                Toast.makeText(getContext(), "Gravação iniciada", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(getContext(), "Erro ao iniciar gravação", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void stopRecording() {
        fileHandler.stopFileRecording();
        videoHandler.stopVideoRecording();
        isRecording = false;
        fabRecord.setImageResource(R.drawable.outline_autostop_24);
        Toast.makeText(getContext(), "Gravação finalizada", Toast.LENGTH_SHORT).show();

        // Navegar para o DataFragment usando Safe Args
        if (currentSessionDir != null) {
            NavDirections action =
                    MapFragmentDirections.actionMapFragmentToDataFragment(currentSessionDir.getAbsolutePath());
            NavHostFragment.findNavController(this).navigate(action);

        }
    }

    private File createSessionDirectory() {
        File root = new File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                "RiderData"
        );
        if (!root.exists() && !root.mkdirs()) {
            return null;
        }
        String ts = new SimpleDateFormat("dd_MM_yyyy_HH_mm_ss", Locale.getDefault()).format(new Date());
        File sessionDir = new File(root, "Collection_" + ts);
        if (sessionDir.mkdirs()) {
            return sessionDir;
        }
        return null;
    }
}