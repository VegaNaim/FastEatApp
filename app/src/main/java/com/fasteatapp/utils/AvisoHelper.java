package com.fasteatapp.utils;

import android.app.Activity;
import android.view.View;

import androidx.core.content.ContextCompat;

import com.fasteatapp.R;
import com.google.android.material.snackbar.Snackbar;

public class AvisoHelper {

    public static void mostrar(Activity activity, String mensaje) {
        View rootView = activity.findViewById(android.R.id.content);
        if (rootView == null) return;

        Snackbar snackbar = Snackbar.make(rootView, mensaje, Snackbar.LENGTH_SHORT);
        snackbar.setBackgroundTint(ContextCompat.getColor(activity, R.color.color_fondo_aviso));
        snackbar.setTextColor(ContextCompat.getColor(activity, R.color.color_texto_aviso));
        snackbar.show();
    }
}