package com.fasteatapp.ui.cafeteria;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fasteatapp.R;
import com.fasteatapp.model.MenuItem;
import com.fasteatapp.repository.MenuRepository;
import com.fasteatapp.service.FastEatMessagingService;
import com.fasteatapp.utils.AvisoHelper;
import com.fasteatapp.utils.VibratorHelper;
import com.fasteatapp.viewmodel.MenuViewModel;
import com.fasteatapp.viewmodel.OrdenViewModel;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CocinaActivity extends AppCompatActivity {

    private static final String CLAVE_ELIMINACION = "ITQ2026";

    private OrdenViewModel ordenViewModel;
    private MenuViewModel menuViewModel;
    private OrdenesAdapter ordenesAdapter;
    private List<MenuItem> listaPlatillosActual = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cocina);

        ImageButton btnRegresar = findViewById(R.id.btnRegresarCocina);
        MaterialButton btnNuevoPlatillo = findViewById(R.id.btnNuevoPlatillo);
        MaterialButton btnEditarPlatillos = findViewById(R.id.btnEditarPlatillos);
        MaterialButton btnEliminarPlatillos = findViewById(R.id.btnEliminarPlatillos);
        RecyclerView rvOrdenes = findViewById(R.id.rvOrdenesCocina);
        rvOrdenes.setLayoutManager(new LinearLayoutManager(this));

        btnRegresar.setOnClickListener(v -> {
            VibratorHelper.vibrarToque(v);
            finish();
        });

        menuViewModel = new ViewModelProvider(this).get(MenuViewModel.class);
        ordenViewModel = new ViewModelProvider(this).get(OrdenViewModel.class);

        menuViewModel.getMenu().observe(this, platillos -> {
            if (platillos != null) {
                listaPlatillosActual = platillos;
            }
        });

        btnNuevoPlatillo.setOnClickListener(v -> {
            VibratorHelper.vibrarToque(v);
            startActivity(new Intent(CocinaActivity.this, AgregarPlatilloActivity.class));
        });

        btnEditarPlatillos.setOnClickListener(v -> {
            VibratorHelper.vibrarToque(v);
            mostrarSelectorEdicion();
        });

        btnEliminarPlatillos.setOnClickListener(v -> {
            VibratorHelper.vibrarToque(v);
            mostrarSelectorEliminacion();
        });

        ordenesAdapter = new OrdenesAdapter((orden, siguienteEstatus) -> {
            ordenViewModel.cambiarEstatus(orden, siguienteEstatus);

            if ("listo".equals(siguienteEstatus)) {
                String folio = orden.getId().substring(0, 6).toUpperCase();
                FastEatMessagingService.mostrarNotificacionLocal(
                        this,
                        "¡Pedido #" + folio + " Listo!",
                        "Tu orden ya está lista para recoger en barra de cafetería."
                );
            }

            AvisoHelper.mostrar(this, "Orden actualizada a: " + siguienteEstatus.toUpperCase());
        });

        rvOrdenes.setAdapter(ordenesAdapter);

        ordenViewModel.getOrdenesActivas().observe(this, ordenes -> {
            ordenesAdapter.actualizarOrdenes(ordenes);
        });
    }

    private void mostrarSelectorEdicion() {
        if (listaPlatillosActual.isEmpty()) {
            AvisoHelper.mostrar(this, "No hay platillos registrados todavía");
            return;
        }

        String[] opciones = new String[listaPlatillosActual.size()];
        for (int i = 0; i < listaPlatillosActual.size(); i++) {
            MenuItem p = listaPlatillosActual.get(i);
            opciones[i] = String.format(Locale.getDefault(), "%s  ($%.2f • %d min)", p.getNombre(), p.getPrecio(), p.getTiempoPreparacion());
        }

        new AlertDialog.Builder(this)
                .setTitle("Selecciona un platillo para editar")
                .setItems(opciones, (dialog, which) -> {
                    MenuItem seleccionado = listaPlatillosActual.get(which);
                    Intent intent = new Intent(CocinaActivity.this, AgregarPlatilloActivity.class);
                    intent.putExtra("platillo_editar", seleccionado);
                    startActivity(intent);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void mostrarSelectorEliminacion() {
        if (listaPlatillosActual.isEmpty()) {
            AvisoHelper.mostrar(this, "No hay platillos registrados todavía");
            return;
        }

        String[] opciones = new String[listaPlatillosActual.size()];
        for (int i = 0; i < listaPlatillosActual.size(); i++) {
            MenuItem p = listaPlatillosActual.get(i);
            opciones[i] = String.format(Locale.getDefault(), "%s  ($%.2f • %d min)", p.getNombre(), p.getPrecio(), p.getTiempoPreparacion());
        }

        new AlertDialog.Builder(this)
                .setTitle("Selecciona el platillo a eliminar")
                .setItems(opciones, (dialog, which) -> {
                    MenuItem seleccionado = listaPlatillosActual.get(which);
                    confirmarEliminacionConClave(seleccionado);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void confirmarEliminacionConClave(MenuItem platillo) {
        EditText etClave = new EditText(this);
        etClave.setHint("Contraseña de autorización");
        etClave.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        LinearLayout contenedor = new LinearLayout(this);
        contenedor.setOrientation(LinearLayout.VERTICAL);
        int margen = (int) (20 * getResources().getDisplayMetrics().density);
        contenedor.setPadding(margen, margen / 2, margen, 0);
        contenedor.addView(etClave);

        new AlertDialog.Builder(this)
                .setTitle("Eliminar \"" + platillo.getNombre() + "\"")
                .setMessage("Esta acción eliminará el platillo del menú para todos los estudiantes. Ingresa la contraseña para confirmar:")
                .setView(contenedor)
                .setPositiveButton("Eliminar Definitivamente", (dialog, which) -> {
                    String ingresada = etClave.getText().toString().trim();
                    if (!CLAVE_ELIMINACION.equals(ingresada)) {
                        AvisoHelper.mostrar(this, "Contraseña incorrecta. No se eliminó el platillo.");
                        return;
                    }

                    menuViewModel.eliminarPlatilloDeFirebase(platillo.getId(), new MenuRepository.SubidaPlatilloCallback() {
                        @Override
                        public void onProgreso(int porcentaje) {}

                        @Override
                        public void onExito() {
                            Toast.makeText(CocinaActivity.this, "Platillo eliminado del menú", Toast.LENGTH_LONG).show();
                        }

                        @Override
                        public void onError(String mensaje) {
                            AvisoHelper.mostrar(CocinaActivity.this, mensaje);
                        }
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}