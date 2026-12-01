package com.devst.appfirebase.ui;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.devst.appfirebase.R;
import com.devst.appfirebase.viewmodel.TareaViewModel;
import com.google.android.material.appbar.MaterialToolbar;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.CopyrightOverlay;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;

/**
 * Muestra en un mapa de OpenStreetMap (librería osmdroid) las tareas que tienen ubicación.
 * Recibe los datos desde MainActivity con un Intent explícito (putExtra).
 * Cada marcador tiene el color de la prioridad: rojo = Alta, amarillo = Media, verde = Baja.
 * osmdroid es gratis y no necesita clave de API ni tarjeta.
 */
public class MapaActivity extends AppCompatActivity {

    // Claves de los datos que envía MainActivity
    public static final String EXTRA_TITULOS = "titulos";
    public static final String EXTRA_PRIORIDADES = "prioridades";
    public static final String EXTRA_LATITUDES = "latitudes";
    public static final String EXTRA_LONGITUDES = "longitudes";

    private MapView mapa;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // osmdroid exige identificar la app (user agent); sin esto los servidores de mapas bloquean las descargas
        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(getPackageName());

        setContentView(R.layout.activity_mapa);
        UiUtils.aplicarInsets(findViewById(R.id.root));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Datos recibidos desde la pantalla anterior
        ArrayList<String> titulos = getIntent().getStringArrayListExtra(EXTRA_TITULOS);
        ArrayList<String> prioridades = getIntent().getStringArrayListExtra(EXTRA_PRIORIDADES);
        double[] latitudes = getIntent().getDoubleArrayExtra(EXTRA_LATITUDES);
        double[] longitudes = getIntent().getDoubleArrayExtra(EXTRA_LONGITUDES);

        if (titulos == null || prioridades == null || latitudes == null || longitudes == null
                || titulos.isEmpty()
                || titulos.size() != latitudes.length || titulos.size() != longitudes.length
                || titulos.size() != prioridades.size()) {
            Toast.makeText(this, R.string.sin_tareas_ubicadas, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        mapa = findViewById(R.id.mapa);
        mapa.setTileSource(TileSourceFactory.MAPNIK);   // mapa estándar de OpenStreetMap
        mapa.setMultiTouchControls(true);               // zoom con dos dedos
        mapa.getOverlays().add(new CopyrightOverlay(this)); // "© OpenStreetMap contributors" (lo exige OSM)

        ArrayList<GeoPoint> puntos = new ArrayList<>();
        for (int i = 0; i < titulos.size(); i++) {
            GeoPoint punto = new GeoPoint(latitudes[i], longitudes[i]);
            puntos.add(punto);

            Marker marcador = new Marker(mapa);
            marcador.setPosition(punto);
            marcador.setTitle(titulos.get(i));
            marcador.setSnippet("Prioridad: " + prioridades.get(i));
            marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marcador.setIcon(iconoDe(prioridades.get(i)));
            mapa.getOverlays().add(marcador);
        }

        // La cámara se ajusta cuando el mapa ya tiene tamaño en pantalla
        final BoundingBox area = BoundingBox.fromGeoPoints(puntos);
        mapa.addOnFirstLayoutListener((v, izq, arriba, der, abajo) -> {
            if (puntos.size() == 1 || (area.getLatitudeSpan() == 0 && area.getLongitudeSpan() == 0)) {
                mapa.getController().setZoom(16.0);
                mapa.getController().setCenter(puntos.get(0));
            } else {
                mapa.zoomToBoundingBox(area, false, 150); // que se vean todos los marcadores
            }
        });
    }

    // Pin del color de la prioridad (el mismo vector pintado de otro color)
    private Drawable iconoDe(String prioridad) {
        int color = R.color.prioridad_media;
        if (TareaViewModel.ALTA.equals(prioridad)) color = R.color.prioridad_alta;
        if (TareaViewModel.BAJA.equals(prioridad)) color = R.color.prioridad_baja;
        Drawable icono = ContextCompat.getDrawable(this, R.drawable.ic_marcador).mutate();
        icono.setTint(ContextCompat.getColor(this, color));
        return icono;
    }

    // osmdroid pide avisarle del ciclo de vida para guardar/liberar recursos del mapa
    @Override
    protected void onResume() {
        super.onResume();
        if (mapa != null) mapa.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapa != null) mapa.onPause();
    }
}
