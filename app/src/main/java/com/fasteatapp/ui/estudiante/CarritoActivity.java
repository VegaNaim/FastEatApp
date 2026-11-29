package com.fasteatapp.ui.estudiante;

import android.content.Context;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.net.ConnectivityManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.fasteatapp.R;
import com.fasteatapp.model.CartItem;
import com.fasteatapp.model.Orden;
import com.fasteatapp.repository.OrdenRepository;
import com.fasteatapp.utils.AvisoHelper;
import com.fasteatapp.utils.GeofencingHelper;
import com.fasteatapp.utils.NetworkReceiver;
import com.fasteatapp.utils.VibratorHelper;
import com.fasteatapp.viewmodel.MenuViewModel;
import com.fasteatapp.viewmodel.OrdenViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.Timestamp;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class CarritoActivity extends AppCompatActivity implements NetworkReceiver.RedCallback {

    private MenuViewModel menuViewModel;
    private OrdenViewModel ordenViewModel;
    private LinearLayout llListaItemsCarrito;
    private EditText etNombreEstudiante;
    private TextView tvResumenCarrito, tvEstadoGps, tvTotalCarrito;
    private MaterialButton btnConfirmarOrden;

    private NetworkReceiver networkReceiver;
    private boolean dentroDelRangoCampus = false;
    private boolean hayInternet = true;
    private String fcmTokenActual = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_carrito);

        ImageButton btnRegresar = findViewById(R.id.btnRegresarCarrito);
        llListaItemsCarrito = findViewById(R.id.llListaItemsCarrito);
        etNombreEstudiante = findViewById(R.id.etNombreEstudiante);
        tvResumenCarrito = findViewById(R.id.tvResumenCarrito);
        tvEstadoGps = findViewById(R.id.tvEstadoGps);
        tvTotalCarrito = findViewById(R.id.tvTotalCarrito);
        btnConfirmarOrden = findViewById(R.id.btnConfirmarOrden);

        networkReceiver = new NetworkReceiver(this);
        hayInternet = NetworkReceiver.estaConectado(this);

        SharedPreferences prefs = getSharedPreferences("fasteat_prefs", MODE_PRIVATE);
        String nombreGuardado = prefs.getString("nombre_estudiante", "");
        if (!nombreGuardado.isEmpty()) {
            etNombreEstudiante.setText(nombreGuardado);
        }

        btnRegresar.setOnClickListener(v -> {
            VibratorHelper.vibrarToque(v);
            finish();
        });

        menuViewModel = new ViewModelProvider(this).get(MenuViewModel.class);
        ordenViewModel = new ViewModelProvider(this).get(OrdenViewModel.class);

        FirebaseMessaging.getInstance().getToken()
                .addOnSuccessListener(token -> fcmTokenActual = token);

        menuViewModel.getCarrito().observe(this, this::renderizarItemsCarrito);
        validarGeofencing();

        btnConfirmarOrden.setOnClickListener(v -> {
            VibratorHelper.vibrarToque(v);
            confirmarPedido();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(networkReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(networkReceiver, filter);
        }
        onEstadoRedCambiado(NetworkReceiver.estaConectado(this));
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(networkReceiver);
    }

    @Override
    public void onEstadoRedCambiado(boolean conectado) {
        hayInternet = conectado;
        List<CartItem> items = menuViewModel.getCarrito().getValue();
        boolean hayProductos = items != null && !items.isEmpty();

        if (!conectado) {
            btnConfirmarOrden.setEnabled(false);
            btnConfirmarOrden.setText("Sin conexión a internet");
        } else {
            btnConfirmarOrden.setText("Confirmar y Enviar a Cocina");
            btnConfirmarOrden.setEnabled(dentroDelRangoCampus && hayProductos);
        }
    }

    private void renderizarItemsCarrito(List<CartItem> items) {
        llListaItemsCarrito.removeAllViews();

        if (items == null || items.isEmpty()) {
            tvResumenCarrito.setText("No hay productos en el carrito.");
            llListaItemsCarrito.addView(tvResumenCarrito);
            tvTotalCarrito.setText("Total a Pagar: $0.00");
            btnConfirmarOrden.setEnabled(false);
            return;
        }

        int colorTexto = ContextCompat.getColor(this, R.color.color_texto_principal);
        float densidad = getResources().getDisplayMetrics().density;
        int anchoEliminar = (int) (115 * densidad);
        int altoEliminar = (int) (46 * densidad);

        for (CartItem item : items) {
            LinearLayout fila = new LinearLayout(this);
            fila.setOrientation(LinearLayout.HORIZONTAL);
            fila.setGravity(Gravity.CENTER_VERTICAL);
            fila.setPadding(0, 12, 0, 12);

            TextView tvDetalle = new TextView(this);
            LinearLayout.LayoutParams paramsTexto = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            paramsTexto.setMarginEnd(12);
            tvDetalle.setLayoutParams(paramsTexto);
            tvDetalle.setTextColor(colorTexto);
            tvDetalle.setTextSize(15f);
            tvDetalle.setText(String.format(
                    Locale.getDefault(),
                    "%dx %s\n$%.2f",
                    item.getCantidad(),
                    item.getNombre(),
                    item.getSubtotal()
            ));

            MaterialButton btnEliminar = new MaterialButton(this);
            btnEliminar.setText("Eliminar");
            btnEliminar.setTextSize(11f);
            btnEliminar.setTextColor(0xFFFFFFFF);
            btnEliminar.setAllCaps(false);
            btnEliminar.setPadding(16, 0, 16, 0);
            btnEliminar.setBackgroundTintList(ColorStateList.valueOf(0xFFDC2626));
            LinearLayout.LayoutParams paramsDel = new LinearLayout.LayoutParams(
                    anchoEliminar, altoEliminar);
            btnEliminar.setLayoutParams(paramsDel);
            btnEliminar.setOnClickListener(v -> {
                VibratorHelper.vibrarToque(v);
                menuViewModel.eliminarDelCarrito(item.getMenuItemId());
                Toast.makeText(this, "Producto eliminado", Toast.LENGTH_SHORT).show();
            });

            fila.addView(tvDetalle);
            fila.addView(btnEliminar);
            llListaItemsCarrito.addView(fila);
        }

        tvTotalCarrito.setText(String.format(
                Locale.getDefault(),
                "Total a Pagar: $%.2f",
                menuViewModel.calcularTotal()
        ));
        btnConfirmarOrden.setEnabled(dentroDelRangoCampus && hayInternet);
    }

    private void validarGeofencing() {
        btnConfirmarOrden.setEnabled(false);
        GeofencingHelper.verificarProximidadCampus(this, new GeofencingHelper.GeofenceCallback() {
            @Override
            public void onResultado(boolean dentroDelRango, float distanciaMetros) {
                dentroDelRangoCampus = dentroDelRango;
                float km = distanciaMetros / 1000f;
                List<CartItem> items = menuViewModel.getCarrito().getValue();
                boolean hayProductos = items != null && !items.isEmpty();

                if (dentroDelRango) {
                    tvEstadoGps.setText(String.format(
                            Locale.getDefault(),
                            "Ubicación válida: estás a %.2f km del campus (límite 3.0 km).",
                            km
                    ));
                    btnConfirmarOrden.setEnabled(hayProductos && hayInternet);
                } else {
                    tvEstadoGps.setText(String.format(
                            Locale.getDefault(),
                            "Fuera de rango: estás a %.2f km del campus. Debes estar a menos de 3.0 km para ordenar.",
                            km
                    ));
                    btnConfirmarOrden.setEnabled(false);
                }
            }

            @Override
            public void onError(String mensaje) {
                tvEstadoGps.setText("⚠️ " + mensaje);
                btnConfirmarOrden.setEnabled(false);
            }
        });
    }

    private void confirmarPedido() {
        if (!hayInternet) {
            AvisoHelper.mostrar(this, "Necesitas conexión a internet para enviar tu orden.");
            return;
        }
        if (!dentroDelRangoCampus) {
            AvisoHelper.mostrar(this, "Debes estar a menos de 3 km del campus.");
            return;
        }

        String estudiante = etNombreEstudiante.getText().toString().trim();
        if (estudiante.isEmpty()) {
            AvisoHelper.mostrar(this, "Ingresa tu nombre o número de control para entregar tu pedido.");
            return;
        }

        List<CartItem> items = menuViewModel.getCarrito().getValue();
        if (items == null || items.isEmpty()) return;

        btnConfirmarOrden.setEnabled(false);
        btnConfirmarOrden.setText("Enviando orden...");

        Orden nuevaOrden = new Orden(
                null,
                estudiante,
                new ArrayList<>(items),
                menuViewModel.calcularTotal(),
                "recibido",
                Timestamp.now(),
                fcmTokenActual
        );

        ordenViewModel.enviarOrden(nuevaOrden, new OrdenRepository.OperacionCallback() {
            @Override
            public void onExito(String ordenId) {
                SharedPreferences prefs = getSharedPreferences("fasteat_prefs", MODE_PRIVATE);
                Set<String> ordenesPropias = new HashSet<>(prefs.getStringSet("ordenes_emitidas_ids", new HashSet<>()));
                ordenesPropias.add(ordenId);

                prefs.edit()
                        .putString("nombre_estudiante", estudiante)
                        .putStringSet("ordenes_emitidas_ids", ordenesPropias)
                        .apply();

                menuViewModel.vaciarCarrito();
                Toast.makeText(CarritoActivity.this, "¡Orden enviada a cocina! Folio: " + ordenId.substring(0, 6).toUpperCase(), Toast.LENGTH_LONG).show();
                finish();
            }

            @Override
            public void onError(String mensaje) {
                btnConfirmarOrden.setEnabled(true);
                btnConfirmarOrden.setText("Confirmar y Enviar a Cocina");
                AvisoHelper.mostrar(CarritoActivity.this, "Error al enviar: " + mensaje);
            }
        });
    }
}