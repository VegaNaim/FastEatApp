package com.fasteatapp.utils;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

public class GeofencingHelper {

    // Coordenadas del Campus (Ejemplo: TecNM Campus Querétaro)
    private static final double CAMPUS_LATITUD = 20.5936;
    private static final double CAMPUS_LONGITUD = -100.4098;
    private static final float RADIO_MAXIMO_METROS = 3000.0f; // 3 km

    public interface GeofenceCallback {
        void onResultado(boolean dentroDelRango, float distanciaMetros);
        void onError(String mensaje);
    }

    @SuppressLint("MissingPermission")
    public static void verificarProximidadCampus(Context context, GeofenceCallback callback) {
        FusedLocationProviderClient fusedLocationClient = LocationServices.getFusedLocationProviderClient(context);

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        float[] resultados = new float[1];
                        Location.distanceBetween(
                                location.getLatitude(),
                                location.getLongitude(),
                                CAMPUS_LATITUD,
                                CAMPUS_LONGITUD,
                                resultados
                        );
                        float distancia = resultados[0];
                        boolean permitido = distancia <= RADIO_MAXIMO_METROS;
                        callback.onResultado(permitido, distancia);
                    } else {
                        callback.onError("No se pudo obtener la ubicación GPS. Activa el GPS del dispositivo.");
                    }
                })
                .addOnFailureListener(e -> callback.onError("Error de GPS: " + e.getMessage()));
    }
}