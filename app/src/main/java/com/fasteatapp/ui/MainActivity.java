package com.fasteatapp.ui;

import android.view.Gravity;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.fasteatapp.R;
import com.fasteatapp.ui.cafeteria.CocinaActivity;
import com.fasteatapp.ui.estudiante.MenuActivity;
import com.fasteatapp.utils.AvisoHelper;
import com.fasteatapp.utils.VibratorHelper;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final int CODIGO_PERMISOS = 100;
    private static final String CLAVE_CAFETERIA = "ITQ2026";

    private Button btnRolEstudiante;
    private Button btnRolCafeteria;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnRolEstudiante = findViewById(R.id.btnRolEstudiante);
        btnRolCafeteria = findViewById(R.id.btnRolCafeteria);

        verificarPermisos();

        btnRolEstudiante.setOnClickListener(v -> {
            VibratorHelper.vibrarToque(v);
            Intent intent = new Intent(MainActivity.this, MenuActivity.class);
            startActivity(intent);
        });

        btnRolCafeteria.setOnClickListener(v -> {
            VibratorHelper.vibrarToque(v);
            solicitarAccesoCafeteria();
        });
    }

    private void solicitarAccesoCafeteria() {
        EditText etClave = new EditText(this);
        etClave.setHint("Ingresa la clave de personal");
        etClave.setGravity(Gravity.CENTER); // Centra la indicación y la contraseña
        etClave.setTextSize(15f);
        etClave.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        LinearLayout contenedor = new LinearLayout(this);
        contenedor.setOrientation(LinearLayout.VERTICAL);
        int margen = (int) (20 * getResources().getDisplayMetrics().density);
        contenedor.setPadding(margen, margen / 2, margen, 0);
        contenedor.addView(etClave);

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle("Acceso Personal de Cafetería")
                .setMessage("Ingresa la contraseña autorizada para administrar pedidos y menú:")
                .setView(contenedor)
                .setPositiveButton("Ingresar", (dialog, which) -> {
                    String ingresada = etClave.getText().toString().trim();
                    if (CLAVE_CAFETERIA.equals(ingresada)) {
                        startActivity(new Intent(MainActivity.this, CocinaActivity.class));
                    } else {
                        AvisoHelper.mostrar(this, "Contraseña incorrecta. Acceso denegado.");
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();

        TextView tvMensaje = dialogo.findViewById(android.R.id.message);
        if (tvMensaje != null) {
            tvMensaje.setTextSize(14f);
        }
    }

    private void verificarPermisos() {
        List<String> permisosFaltantes = new ArrayList<>();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            permisosFaltantes.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                permisosFaltantes.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }

        if (!permisosFaltantes.isEmpty()) {
            ActivityCompat.requestPermissions(
                    this,
                    permisosFaltantes.toArray(new String[0]),
                    CODIGO_PERMISOS
            );
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CODIGO_PERMISOS) {
            for (int i = 0; i < permissions.length; i++) {
                if (grantResults[i] != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "Se requieren permisos de GPS y notificaciones para operar FastEat.", Toast.LENGTH_LONG).show();
                    break;
                }
            }
        }
    }
}