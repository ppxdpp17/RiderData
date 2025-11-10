package com.example.appdrawer;

import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.view.PreviewView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavDirections;
import androidx.navigation.fragment.NavHostFragment;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import org.osmdroid.api.IMapController;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;
import java.util.Locale;

public class MapFragment extends Fragment {

    //UI
    private MapView mapView;
    private IMapController mapController;
    private MyLocationNewOverlay myLocationOverlay;
    private TextView tvSpeed;
    private FloatingActionButton fabRecord;
    private PreviewView previewView;

    //ViewModel
    private MainViewModel mainViewModel;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mainViewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        //Ligar UI
        tvSpeed = view.findViewById(R.id.tvSpeed);
        fabRecord = view.findViewById(R.id.fab_record);
        previewView = view.findViewById(R.id.previewViewMap);
        mapView = view.findViewById(R.id.map_view);

        setupMap();

        //Configurar observers para reagir a mudanças no ViewModel
        setupObservers();

        //O OnClickListener apenas delega a ação para o ViewModel
        fabRecord.setOnClickListener(v -> {
            Boolean isServiceReady = mainViewModel.isServiceReady.getValue();
            Boolean isCurrentlyRecording = mainViewModel.isRecording.getValue();

            // Se o serviço ainda não estiver pronto, não deixamos iniciar/parar
            if (isServiceReady == null || !isServiceReady) {
                Toast.makeText(getContext(), "O serviço ainda não está pronto.", Toast.LENGTH_SHORT).show();
                return;
            }

            if (isCurrentlyRecording != null && isCurrentlyRecording) {
                // Se já está a gravar -> parar
                mainViewModel.stopRecording();
            } else {
                // Se não está a gravar -> iniciar
                mainViewModel.startRecording();
            }
        });
    }

    private void setupObservers() {
        // começa desactivado até o serviço estar pronto
        fabRecord.setEnabled(false);

        // ativa/desativa o botão quando o serviço fica pronto
        mainViewModel.isServiceReady.observe(getViewLifecycleOwner(), isReady -> {
            fabRecord.setEnabled(isReady != null && isReady);
        });

        // actualiza o ícone do botão conforme o estado da gravação
        mainViewModel.isRecording.observe(getViewLifecycleOwner(), isRecording -> {
            if (isRecording != null && isRecording) {
                fabRecord.setImageResource(R.drawable.stopbtn); // icon de stop
            } else {
                fabRecord.setImageResource(R.drawable.startbtn); // icon de start
            }
        });

        // restantes observers (localização, navegação, toast)
        mainViewModel.locationData.observe(getViewLifecycleOwner(), this::updateMapAndSpeed);

        mainViewModel.navigateToDataFragment.observe(getViewLifecycleOwner(), sessionPath -> {
            if (sessionPath != null) {
                MapFragmentDirections.ActionMapFragmentToDataFragment action =
                        MapFragmentDirections.actionMapFragmentToDataFragment(sessionPath);
                NavHostFragment.findNavController(this).navigate(action);
                mainViewModel.onDataFragmentNavigationComplete();
            }
        });

        mainViewModel.toastMessage.observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
                mainViewModel.onToastMessageShown();
            }
        });
    }


    private void updateMapAndSpeed(Location location) {
        if (location == null) return;

        float speedKmh = location.getSpeed() * 3.6f;
        tvSpeed.setText(String.format(Locale.getDefault(), "%.0f", speedKmh));

        //Centraliza o mapa na primeira localização recebida
        if (mapView.getZoomLevelDouble() < 10) { //Assume que o mapa não foi centrado (ainda)
            GeoPoint userLocation = new GeoPoint(location.getLatitude(), location.getLongitude());
            mapController.animateTo(userLocation);
        }
    }

    //Métodos de ciclo de vida e do mapa (controlada pelo ViewModel)
    @Override
    public void onResume() {
        super.onResume();
        mapView.onResume();
        mainViewModel.startGpsUpdates();
        // Quando o fragment fica visível, LIGAMOS a preview
        mainViewModel.attachPreview(previewView);
    }

    @Override
    public void onPause() {
        super.onPause();
        mapView.onPause();
        mainViewModel.stopGpsUpdates();
        // Quando o fragment fica invisível, DESLIGAMOS a preview
        mainViewModel.detachPreview();
    }

    private void setupMap() {
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapController = mapView.getController();
        mapController.setZoom(18.0);
        myLocationOverlay = new MyLocationNewOverlay(new GpsMyLocationProvider(requireContext()), mapView);
        myLocationOverlay.enableMyLocation();
        myLocationOverlay.enableFollowLocation();
        mapView.getOverlays().add(myLocationOverlay);
    }
}