package com.fasteatapp.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

public class NetworkReceiver extends BroadcastReceiver {

    public interface RedCallback {
        void onEstadoRedCambiado(boolean conectado);
    }

    private final RedCallback callback;

    public NetworkReceiver(RedCallback callback) {
        this.callback = callback;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (callback != null) {
            callback.onEstadoRedCambiado(estaConectado(context));
        }
    }

    public static boolean estaConectado(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;

        Network redActiva = cm.getActiveNetwork();
        if (redActiva == null) return false;

        NetworkCapabilities capacidades = cm.getNetworkCapabilities(redActiva);
        return capacidades != null && (
                capacidades.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        capacidades.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                        capacidades.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        );
    }
}