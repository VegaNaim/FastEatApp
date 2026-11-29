package com.fasteatapp.ui.estudiante;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fasteatapp.R;
import com.fasteatapp.model.CartItem;
import com.fasteatapp.model.MenuItem;
import com.fasteatapp.model.Orden;
import com.fasteatapp.service.FastEatMessagingService;
import com.fasteatapp.utils.AvisoHelper;
import com.fasteatapp.utils.NetworkReceiver;
import com.fasteatapp.utils.VibratorHelper;
import com.fasteatapp.viewmodel.MenuViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MenuActivity extends AppCompatActivity implements NetworkReceiver.RedCallback {

    private static final long INTERVALO_REFRESCO_TIEMPO_MS = 30000L;

    private MenuViewModel menuViewModel;
    private MenuAdapter menuAdapter;
    private MaterialButton btnIrAlCarrito;
    private MaterialButton btnCatTodos, btnCatDesayunos, btnCatComidas, btnCatBebidas;
    private CardView cardEstadoOrden, cardAvisoOffline;
    private LinearLayout contenedorOrdenesPropias;

    private NetworkReceiver networkReceiver;
    private final List<ListenerRegistration> listenersPedidos = new ArrayList<>();
    private final Map<String, Orden> mapaOrdenesPropias = new LinkedHashMap<>();
    private final Map<String, String> estadosNotificados = new HashMap<>();

    private final Handler handlerTemporizador = new Handler(Looper.getMainLooper());
    private final Runnable runnableTemporizador = new Runnable() {
        @Override
        public void run() {
            renderizarBannersPedidosPropios();
            handlerTemporizador.postDelayed(this, INTERVALO_REFRESCO_TIEMPO_MS);
        }
    };

    private List<MenuItem> listaCompletaMenu = new ArrayList<>();
    private String categoriaSeleccionada = "Todos";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);

        findViewById(R.id.btnRegresarMenu).setOnClickListener(v -> {
            VibratorHelper.vibrarToque(v);
            finish();
        });

        RecyclerView rvMenu = findViewById(R.id.rvMenu);
        btnIrAlCarrito = findViewById(R.id.btnIrAlCarrito);
        cardEstadoOrden = findViewById(R.id.cardEstadoOrden);
        cardAvisoOffline = findViewById(R.id.cardAvisoOffline);

        // Prepara contenedor interno para mostrar 1 o múltiples pedidos propios del dispositivo
        cardEstadoOrden.setCardBackgroundColor(Color.TRANSPARENT);
        cardEstadoOrden.setCardElevation(0f);
        cardEstadoOrden.removeAllViews();
        contenedorOrdenesPropias = new LinearLayout(this);
        contenedorOrdenesPropias.setOrientation(LinearLayout.VERTICAL);
        cardEstadoOrden.addView(contenedorOrdenesPropias);

        btnCatTodos = findViewById(R.id.btnCatTodos);
        btnCatDesayunos = findViewById(R.id.btnCatDesayunos);
        btnCatComidas = findViewById(R.id.btnCatComidas);
        btnCatBebidas = findViewById(R.id.btnCatBebidas);

        networkReceiver = new NetworkReceiver(this);
        onEstadoRedCambiado(NetworkReceiver.estaConectado(this));

        rvMenu.setLayoutManager(new LinearLayoutManager(this));
        menuViewModel = new ViewModelProvider(this).get(MenuViewModel.class);

        menuAdapter = new MenuAdapter(platillo -> {
            menuViewModel.agregarAlCarrito(platillo);
            AvisoHelper.mostrar(this, "Agregado al carrito: " + platillo.getNombre());
        });
        rvMenu.setAdapter(menuAdapter);

        configurarFiltrosCategoria();

        menuViewModel.getMenu().observe(this, listaPlatillos -> {
            listaCompletaMenu = listaPlatillos != null ? listaPlatillos : new ArrayList<>();
            aplicarFiltroCategoria();
        });

        menuViewModel.getCarrito().observe(this, items -> {
            int totalPiezas = 0;
            for (CartItem item : items) {
                totalPiezas += item.getCantidad();
            }
            double totalDinero = menuViewModel.calcularTotal();
            btnIrAlCarrito.setText(String.format(
                    Locale.getDefault(),
                    "Ver Carrito (%d productos) - $%.2f",
                    totalPiezas,
                    totalDinero
            ));
        });

        btnIrAlCarrito.setOnClickListener(v -> {
            VibratorHelper.vibrarToque(v);
            if (menuViewModel.getCarrito().getValue() == null || menuViewModel.getCarrito().getValue().isEmpty()) {
                AvisoHelper.mostrar(this, "Tu carrito está vacío");
            } else {
                startActivity(new Intent(MenuActivity.this, CarritoActivity.class));
            }
        });
    }

    private void iniciarSeguimientoPedidosPropios() {
        detenerListenersPedidos();
        mapaOrdenesPropias.clear();

        SharedPreferences prefs = getSharedPreferences("fasteat_prefs", MODE_PRIVATE);
        Set<String> idsPropios = new HashSet<>(prefs.getStringSet("ordenes_emitidas_ids", new HashSet<>()));

        if (idsPropios.isEmpty()) {
            cardEstadoOrden.setVisibility(View.GONE);
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        for (String ordenId : idsPropios) {
            if (ordenId == null || ordenId.trim().isEmpty()) continue;

            ListenerRegistration reg = db.collection("ordenes")
                    .document(ordenId)
                    .addSnapshotListener((doc, error) -> {
                        if (error != null) return;

                        if (doc == null || !doc.exists()) {
                            eliminarOrdenLocal(ordenId);
                            mapaOrdenesPropias.remove(ordenId);
                            renderizarBannersPedidosPropios();
                            return;
                        }

                        Orden orden = doc.toObject(Orden.class);
                        if (orden == null) return;
                        orden.setId(doc.getId());

                        mapaOrdenesPropias.put(doc.getId(), orden);
                        renderizarBannersPedidosPropios();

                        String folio = doc.getId().substring(0, Math.min(6, doc.getId().length())).toUpperCase();
                        String cliente = orden.getUsuario_id() != null ? orden.getUsuario_id() : "Estudiante";
                        String estatus = orden.getEstatus() != null ? orden.getEstatus() : "recibido";

                        String estadoPrevio = estadosNotificados.get(doc.getId());
                        if (!estatus.equals(estadoPrevio)) {
                            estadosNotificados.put(doc.getId(), estatus);
                            FastEatMessagingService.mostrarProgresoPedido(
                                    this,
                                    folio,
                                    cliente,
                                    estatus,
                                    orden.getTiempoEstimadoMinutos()
                            );
                        }
                    });
            listenersPedidos.add(reg);
        }
    }

    private String construirTextoPreparando(Orden orden, String folio, String cliente) {
        int estimados = orden.getTiempoEstimadoMinutos() > 0 ? orden.getTiempoEstimadoMinutos() : 10;
        long inicio = orden.getInicioPreparacionMillis();

        if (inicio > 0) {
            long transcurridoMin = (System.currentTimeMillis() - inicio) / 60000L;
            long restantes = Math.max(1L, estimados - transcurridoMin);
            return String.format(
                    Locale.getDefault(),
                    "Pedido #%s (%s): PREPARANDO • ~%d min restantes",
                    folio,
                    cliente,
                    restantes
            );
        }

        return String.format(
                Locale.getDefault(),
                "Pedido #%s (%s): PREPARANDO (~%d min)",
                folio,
                cliente,
                estimados
        );
    }

    private void renderizarBannersPedidosPropios() {
        contenedorOrdenesPropias.removeAllViews();

        if (mapaOrdenesPropias.isEmpty()) {
            cardEstadoOrden.setVisibility(View.GONE);
            return;
        }

        cardEstadoOrden.setVisibility(View.VISIBLE);
        float densidad = getResources().getDisplayMetrics().density;
        int pad = (int) (13 * densidad);
        int margenInferior = (int) (8 * densidad);

        for (Orden orden : mapaOrdenesPropias.values()) {
            String id = orden.getId();
            String folio = id.substring(0, Math.min(6, id.length())).toUpperCase();
            String cliente = orden.getUsuario_id() != null ? orden.getUsuario_id() : "Estudiante";
            String estatus = orden.getEstatus() != null ? orden.getEstatus() : "recibido";

            int colorFondo;
            String textoBanner;
            boolean esEntregado = "entregado".equals(estatus);

            switch (estatus) {
                case "preparando":
                    colorFondo = Color.parseColor("#2563EB");
                    textoBanner = construirTextoPreparando(orden, folio, cliente);
                    break;
                case "listo":
                    colorFondo = Color.parseColor("#16A34A");
                    textoBanner = "Pedido #" + folio + " (" + cliente + "): ¡LISTO PARA RECOGER EN CAJA!";
                    break;
                case "entregado":
                    colorFondo = Color.parseColor("#0D9488");
                    textoBanner = "Pedido #" + folio + " (" + cliente + "): ENTREGADO • Toca para cerrar";
                    break;
                default:
                    colorFondo = Color.parseColor("#FF6600");
                    textoBanner = "Pedido #" + folio + " (" + cliente + "): RECIBIDO (En cola)";
                    break;
            }

            GradientDrawable fondo = new GradientDrawable();
            fondo.setColor(colorFondo);
            fondo.setCornerRadius(12 * densidad);

            TextView tvPedido = new TextView(this);
            tvPedido.setBackground(fondo);
            tvPedido.setPadding(pad, pad, pad, pad);
            tvPedido.setText(textoBanner);
            tvPedido.setTextColor(Color.WHITE);
            tvPedido.setTextSize(13.5f);
            tvPedido.setTypeface(null, Typeface.BOLD);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.bottomMargin = margenInferior;
            tvPedido.setLayoutParams(params);

            if (esEntregado) {
                tvPedido.setOnClickListener(v -> {
                    VibratorHelper.vibrarToque(v);
                    eliminarOrdenLocal(id);
                    mapaOrdenesPropias.remove(id);
                    renderizarBannersPedidosPropios();
                });
            }

            contenedorOrdenesPropias.addView(tvPedido);
        }
    }

    private void eliminarOrdenLocal(String ordenId) {
        SharedPreferences prefs = getSharedPreferences("fasteat_prefs", MODE_PRIVATE);
        Set<String> idsPropios = new HashSet<>(prefs.getStringSet("ordenes_emitidas_ids", new HashSet<>()));
        if (idsPropios.remove(ordenId)) {
            prefs.edit().putStringSet("ordenes_emitidas_ids", idsPropios).apply();
        }
    }

    private void detenerListenersPedidos() {
        for (ListenerRegistration reg : listenersPedidos) {
            reg.remove();
        }
        listenersPedidos.clear();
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
        iniciarSeguimientoPedidosPropios();
        handlerTemporizador.removeCallbacks(runnableTemporizador);
        handlerTemporizador.postDelayed(runnableTemporizador, INTERVALO_REFRESCO_TIEMPO_MS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(networkReceiver);
        detenerListenersPedidos();
        handlerTemporizador.removeCallbacks(runnableTemporizador);
    }

    @Override
    public void onEstadoRedCambiado(boolean conectado) {
        if (cardAvisoOffline != null) {
            cardAvisoOffline.setVisibility(conectado ? View.GONE : View.VISIBLE);
        }
    }

    private void configurarFiltrosCategoria() {
        View.OnClickListener listenerCategoria = v -> {
            VibratorHelper.vibrarToque(v);
            if (v.getId() == R.id.btnCatDesayunos) {
                categoriaSeleccionada = "Desayunos";
            } else if (v.getId() == R.id.btnCatComidas) {
                categoriaSeleccionada = "Comidas";
            } else if (v.getId() == R.id.btnCatBebidas) {
                categoriaSeleccionada = "Bebidas";
            } else {
                categoriaSeleccionada = "Todos";
            }
            actualizarEstiloBotonesCategoria();
            aplicarFiltroCategoria();
        };

        btnCatTodos.setOnClickListener(listenerCategoria);
        btnCatDesayunos.setOnClickListener(listenerCategoria);
        btnCatComidas.setOnClickListener(listenerCategoria);
        btnCatBebidas.setOnClickListener(listenerCategoria);
        actualizarEstiloBotonesCategoria();
    }

    private void actualizarEstiloBotonesCategoria() {
        int colorActivo = ContextCompat.getColor(this, R.color.color_primario);
        int colorInactivo = ContextCompat.getColor(this, R.color.color_boton_secundario);
        int textoInactivo = ContextCompat.getColor(this, R.color.color_texto_boton_secundario);

        MaterialButton[] botones = {btnCatTodos, btnCatDesayunos, btnCatComidas, btnCatBebidas};
        String[] nombres = {"Todos", "Desayunos", "Comidas", "Bebidas"};

        for (int i = 0; i < botones.length; i++) {
            boolean activo = nombres[i].equalsIgnoreCase(categoriaSeleccionada);
            botones[i].setBackgroundTintList(ColorStateList.valueOf(activo ? colorActivo : colorInactivo));
            botones[i].setTextColor(activo ? Color.WHITE : textoInactivo);
        }
    }

    private void aplicarFiltroCategoria() {
        if ("Todos".equalsIgnoreCase(categoriaSeleccionada)) {
            menuAdapter.actualizarLista(listaCompletaMenu);
            return;
        }

        String filtroNorm = normalizarTexto(categoriaSeleccionada);
        List<MenuItem> filtrados = new ArrayList<>();
        for (MenuItem item : listaCompletaMenu) {
            if (item.getCategoria() != null) {
                String catItem = normalizarTexto(item.getCategoria());
                if (catItem.contains(filtroNorm) || filtroNorm.contains(catItem)) {
                    filtrados.add(item);
                }
            }
        }
        menuAdapter.actualizarLista(filtrados);
    }

    private String normalizarTexto(String texto) {
        String sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return sinAcentos.trim().toLowerCase(Locale.ROOT);
    }
}