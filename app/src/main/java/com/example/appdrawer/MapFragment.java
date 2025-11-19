package com.example.appdrawer;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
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
import androidx.core.content.ContextCompat;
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
            Boolean isServiceReady = mainViewModel.isCameraReady.getValue();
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
        fabRecord.setEnabled(false); // Começa desativado por defeito

        // NOVO: Observador para o estado da CÂMARA
        // O botão só fica ativo quando o RecordingService der o "sinal verde"
        mainViewModel.isCameraReady.observe(getViewLifecycleOwner(), isReady -> {
            if (isReady != null && isReady) {
                fabRecord.setEnabled(true);
            }
        });

        //Observa o estado da gravação para mudar o ícone do botão
        mainViewModel.isRecording.observe(getViewLifecycleOwner(), isRecording -> {
            if (isRecording != null) {
                if (isRecording) {
                    fabRecord.setImageResource(R.drawable.stop);
                } else {
                    fabRecord.setImageResource(R.drawable.start);
                }
            }
            // Garante que o botão está clicável se a câmara estiver pronta
            if(mainViewModel.isCameraReady.getValue() != null && mainViewModel.isCameraReady.getValue()){
                fabRecord.setEnabled(true);
            }
        });

        //Observa as atualizações de localização
        mainViewModel.locationData.observe(getViewLifecycleOwner(), this::updateMapAndSpeed);

        //Observa o evento de navegação
        mainViewModel.navigateToDataFragment.observe(getViewLifecycleOwner(), sessionPath -> {
            if (sessionPath != null) {
                MapFragmentDirections.ActionMapFragmentToDataFragment action =
                        MapFragmentDirections.actionMapFragmentToDataFragment(sessionPath);
                NavHostFragment.findNavController(this).navigate((NavDirections) action);
                mainViewModel.onDataFragmentNavigationComplete(); //Avisa o ViewModel que a navegação foi feita
            }
        });

        //Observa as mensagens Toast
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

        int iconSize = dpToPx(40);
        myLocationOverlay.setPersonIcon(getBitmapFromDrawable(R.drawable.mota, iconSize, iconSize));
        myLocationOverlay.setPersonAnchor(0.5f, 0.5f);
        myLocationOverlay.setDirectionAnchor(0.5f, 0.5f);
        myLocationOverlay.setDrawAccuracyEnabled(false);




        myLocationOverlay.enableMyLocation();
        myLocationOverlay.enableFollowLocation();
        mapView.getOverlays().add(myLocationOverlay);
    }

    // Método auxiliar para converter Vector Drawable ou PNG em Bitmap
    private Bitmap getBitmapFromDrawable(int drawableRes, int widthPx, int heightPx) {
        Drawable drawable = ContextCompat.getDrawable(requireContext(), drawableRes);
        if (drawable == null) return null;

        // Cria o bitmap com o tamanho EXATO que pedimos
        Bitmap bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888);

        Canvas canvas = new Canvas(bitmap);
        // Define os limites do desenho para preencher o tamanho pedido
        drawable.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
        drawable.draw(canvas);

        return bitmap;
    }

    // Método auxiliar para converter DP (Density-independent Pixels) em PX (Pixeis reais)
    // Isto é CRUCIAL para que o ícone tenha o mesmo tamanho físico em qualquer telemóvel
    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}