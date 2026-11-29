package com.fasteatapp.ui.cafeteria;

import android.annotation.SuppressLint;
import android.net.Uri;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.fasteatapp.R;
import com.fasteatapp.model.MenuItem;
import com.fasteatapp.repository.MenuRepository;
import com.fasteatapp.utils.AvisoHelper;
import com.fasteatapp.utils.VibratorHelper;
import com.fasteatapp.viewmodel.MenuViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.Locale;

public class AgregarPlatilloActivity extends AppCompatActivity {

    private ImageView ivPreviewPlatillo;
    private EditText etNombre, etDescripcion, etPrecio, etCategoria, etTiempo;
    private SwitchMaterial swDisponible;
    private ProgressBar pbSubida;
    private TextView tvEstadoSubida;
    private MaterialButton btnSeleccionarFoto, btnGuardarPlatillo;

    private Uri imagenUriSeleccionada = null;
    private MenuViewModel menuViewModel;
    private MenuItem platilloEditar = null;

    private final ActivityResultLauncher<String> selectorGaleria =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    imagenUriSeleccionada = uri;
                    ivPreviewPlatillo.setImageURI(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_agregar_platillo);

        ImageButton btnRegresar = findViewById(R.id.btnRegresarPlatillo);
        ivPreviewPlatillo = findViewById(R.id.ivPreviewPlatillo);
        etNombre = findViewById(R.id.etNombrePlatillo);
        etDescripcion = findViewById(R.id.etDescripcionPlatillo);
        etPrecio = findViewById(R.id.etPrecioPlatillo);
        etCategoria = findViewById(R.id.etCategoriaPlatillo);
        etTiempo = findViewById(R.id.etTiempoPlatillo);
        swDisponible = findViewById(R.id.swDisponiblePlatillo);
        pbSubida = findViewById(R.id.pbSubidaStorage);
        tvEstadoSubida = findViewById(R.id.tvEstadoSubida);
        btnSeleccionarFoto = findViewById(R.id.btnSeleccionarFoto);
        btnGuardarPlatillo = findViewById(R.id.btnGuardarPlatillo);

        habilitarScrollEnCampo(etNombre);
        habilitarScrollEnCampo(etDescripcion);
        habilitarScrollEnCampo(etPrecio);
        habilitarScrollEnCampo(etCategoria);
        habilitarScrollEnCampo(etTiempo);

        btnRegresar.setOnClickListener(v -> {
            VibratorHelper.vibrarToque(v);
            finish();
        });

        swDisponible.setOnCheckedChangeListener((buttonView, isChecked) -> {
            VibratorHelper.vibrarToque(buttonView);
            swDisponible.setText(isChecked ? "Estado: Disponible en menú" : "Estado: AGOTADO (no disponible)");
        });

        menuViewModel = new ViewModelProvider(this).get(MenuViewModel.class);

        if (getIntent().hasExtra("platillo_editar")) {
            platilloEditar = (MenuItem) getIntent().getSerializableExtra("platillo_editar");
        }

        if (platilloEditar != null) {
            etNombre.setText(platilloEditar.getNombre());
            etDescripcion.setText(platilloEditar.getDescripcion());
            etPrecio.setText(String.format(Locale.US, "%.2f", platilloEditar.getPrecio()));
            etCategoria.setText(platilloEditar.getCategoria());
            etTiempo.setText(String.valueOf(platilloEditar.getTiempoPreparacion()));
            swDisponible.setVisibility(View.VISIBLE);
            swDisponible.setChecked(platilloEditar.isDisponible());
            swDisponible.setText(platilloEditar.isDisponible()
                    ? "Estado: Disponible en menú"
                    : "Estado: AGOTADO (no disponible)");
            btnSeleccionarFoto.setText("Cambiar Foto (Opcional)");
            btnGuardarPlatillo.setText("Guardar Cambios del Platillo");

            if (platilloEditar.getFoto_url() != null && !platilloEditar.getFoto_url().isEmpty()) {
                Glide.with(this)
                        .load(platilloEditar.getFoto_url())
                        .into(ivPreviewPlatillo);
            }
        } else {
            swDisponible.setVisibility(View.GONE);
        }

        btnSeleccionarFoto.setOnClickListener(v -> {
            VibratorHelper.vibrarToque(v);
            selectorGaleria.launch("image/*");
        });

        btnGuardarPlatillo.setOnClickListener(v -> {
            VibratorHelper.vibrarToque(v);
            validarYGuardar();
        });
    }

    @SuppressLint("ClickableViewAccessibility")
    private void habilitarScrollEnCampo(EditText editText) {
        editText.setOnTouchListener((v, event) -> {
            boolean puedeScrollVertical = v.canScrollVertically(1) || v.canScrollVertically(-1);
            boolean puedeScrollHorizontal = v.canScrollHorizontally(1) || v.canScrollHorizontally(-1);

            if (puedeScrollVertical || puedeScrollHorizontal) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
                int accion = event.getAction() & MotionEvent.ACTION_MASK;
                if (accion == MotionEvent.ACTION_UP || accion == MotionEvent.ACTION_CANCEL) {
                    v.getParent().requestDisallowInterceptTouchEvent(false);
                }
            }
            return false;
        });
    }

    private void validarYGuardar() {
        String nombre = etNombre.getText().toString().trim();
        String descripcion = etDescripcion.getText().toString().trim();
        String precioStr = etPrecio.getText().toString().trim();
        String categoria = etCategoria.getText().toString().trim();
        String tiempoStr = etTiempo.getText().toString().trim();

        if (platilloEditar == null && imagenUriSeleccionada == null) {
            AvisoHelper.mostrar(this, "Selecciona primero una fotografía del platillo");
            return;
        }
        if (nombre.isEmpty() || descripcion.isEmpty() || precioStr.isEmpty() || categoria.isEmpty() || tiempoStr.isEmpty()) {
            AvisoHelper.mostrar(this, "Llena todos los campos del platillo");
            return;
        }

        double precio;
        try {
            precio = Double.parseDouble(precioStr);
        } catch (NumberFormatException e) {
            AvisoHelper.mostrar(this, "Ingresa un precio válido");
            return;
        }

        int tiempoPreparacion;
        try {
            tiempoPreparacion = Integer.parseInt(tiempoStr);
            if (tiempoPreparacion <= 0) {
                AvisoHelper.mostrar(this, "El tiempo debe ser mayor a 0 minutos");
                return;
            }
        } catch (NumberFormatException e) {
            AvisoHelper.mostrar(this, "Ingresa un tiempo válido en minutos");
            return;
        }

        btnGuardarPlatillo.setEnabled(false);

        if (platilloEditar == null) {
            pbSubida.setVisibility(View.VISIBLE);
            pbSubida.setProgress(0);
            tvEstadoSubida.setText("Procesando fotografía: 0%");

            menuViewModel.registrarNuevoPlatillo(
                    this,
                    imagenUriSeleccionada,
                    nombre,
                    descripcion,
                    precio,
                    categoria,
                    tiempoPreparacion,
                    new MenuRepository.SubidaPlatilloCallback() {
                        @Override
                        public void onProgreso(int porcentaje) {
                            pbSubida.setProgress(porcentaje);
                            tvEstadoSubida.setText("Guardando platillo: " + porcentaje + "%");
                        }

                        @Override
                        public void onExito() {
                            Toast.makeText(AgregarPlatilloActivity.this, "¡Platillo publicado en el menú!", Toast.LENGTH_LONG).show();
                            finish();
                        }

                        @Override
                        public void onError(String mensaje) {
                            btnGuardarPlatillo.setEnabled(true);
                            pbSubida.setVisibility(View.GONE);
                            tvEstadoSubida.setText("");
                            AvisoHelper.mostrar(AgregarPlatilloActivity.this, mensaje);
                        }
                    }
            );
        } else {
            if (imagenUriSeleccionada != null) {
                pbSubida.setVisibility(View.VISIBLE);
                pbSubida.setProgress(0);
                tvEstadoSubida.setText("Procesando nueva fotografía: 0%");
            } else {
                tvEstadoSubida.setText("Actualizando datos en Firebase...");
            }

            menuViewModel.actualizarPlatilloExistente(
                    this,
                    platilloEditar.getId(),
                    imagenUriSeleccionada,
                    platilloEditar.getFoto_url(),
                    nombre,
                    descripcion,
                    precio,
                    categoria,
                    tiempoPreparacion,
                    swDisponible.isChecked(),
                    new MenuRepository.SubidaPlatilloCallback() {
                        @Override
                        public void onProgreso(int porcentaje) {
                            pbSubida.setProgress(porcentaje);
                            tvEstadoSubida.setText("Actualizando platillo: " + porcentaje + "%");
                        }

                        @Override
                        public void onExito() {
                            Toast.makeText(AgregarPlatilloActivity.this, "¡Platillo actualizado correctamente!", Toast.LENGTH_LONG).show();
                            finish();
                        }

                        @Override
                        public void onError(String mensaje) {
                            btnGuardarPlatillo.setEnabled(true);
                            pbSubida.setVisibility(View.GONE);
                            tvEstadoSubida.setText("");
                            AvisoHelper.mostrar(AgregarPlatilloActivity.this, mensaje);
                        }
                    }
            );
        }
    }
}