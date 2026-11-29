package com.fasteatapp.ui.estudiante;

import android.annotation.SuppressLint;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.text.method.ScrollingMovementMethod;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.text.HtmlCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.fasteatapp.R;
import com.fasteatapp.model.MenuItem;
import com.fasteatapp.utils.VibratorHelper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MenuAdapter extends RecyclerView.Adapter<MenuAdapter.MenuViewHolder> {

    private List<MenuItem> listaPlatillos = new ArrayList<>();
    private final OnAgregarClickListener listener;
    private final Set<String> expandidos = new HashSet<>();

    public interface OnAgregarClickListener {
        void onAgregarClick(MenuItem platillo);
    }

    public MenuAdapter(OnAgregarClickListener listener) {
        this.listener = listener;
    }

    public void actualizarLista(List<MenuItem> nuevaLista) {
        this.listaPlatillos = nuevaLista != null ? nuevaLista : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MenuViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_menu, parent, false);
        return new MenuViewHolder(vista);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public void onBindViewHolder(@NonNull MenuViewHolder holder, int position) {
        MenuItem platillo = listaPlatillos.get(position);
        String clave = platillo.getId() != null ? platillo.getId() : String.valueOf(position);
        boolean estaExpandido = expandidos.contains(clave);
        boolean disponible = platillo.isDisponible();
        int minutos = platillo.getTiempoPreparacion();

        if (disponible) {
            holder.tvNombre.setText(platillo.getNombre());
            holder.ivFoto.setAlpha(1.0f);
            holder.btnAgregar.setEnabled(true);
            holder.btnAgregar.setText("+ Agregar");
            holder.btnAgregar.setBackgroundTintList(
                    ContextCompat.getColorStateList(holder.itemView.getContext(), R.color.color_primario)
            );
        } else {
            holder.tvNombre.setText(HtmlCompat.fromHtml(
                    platillo.getNombre() + " <font color='#EF4444'><b>(AGOTADO)</b></font>",
                    HtmlCompat.FROM_HTML_MODE_COMPACT
            ));
            holder.ivFoto.setAlpha(0.45f);
            holder.btnAgregar.setEnabled(false);
            holder.btnAgregar.setText("Agotado");
            holder.btnAgregar.setBackgroundTintList(ColorStateList.valueOf(0xFF64748B));
        }

        holder.tvPrecio.setText(String.format(Locale.getDefault(), "$%.2f", platillo.getPrecio()));

        String categoria = (platillo.getCategoria() != null && !platillo.getCategoria().trim().isEmpty())
                ? platillo.getCategoria().trim()
                : "General";
        String descripcion = platillo.getDescripcion() != null ? platillo.getDescripcion().trim() : "";

        if (estaExpandido) {
            holder.tvDescripcion.setMaxLines(8);
            holder.tvDescripcion.setEllipsize(null);
            holder.tvDescripcion.setVerticalScrollBarEnabled(true);
            holder.tvDescripcion.setMovementMethod(new ScrollingMovementMethod());
            holder.tvDescripcion.scrollTo(0, 0);

            String[] partes = descripcion.split("\\s*,\\s*|\\n+");
            StringBuilder listaHtml = new StringBuilder();
            for (String parte : partes) {
                if (!parte.trim().isEmpty()) {
                    String capitalizada = parte.trim().substring(0, 1).toUpperCase() + parte.trim().substring(1);
                    listaHtml.append("&nbsp;&nbsp;• ").append(capitalizada).append("<br>");
                }
            }

            String estadoTexto = disponible ? "Disponible" : "<font color='#EF4444'><b>AGOTADO</b></font>";
            String fichaHtml =
                    "<b>⏱️ Preparación:</b> ~" + minutos + " min<br>" +
                            "<b>📂 Categoría:</b> " + categoria + "<br>" +
                            "<b>📌 Disponibilidad:</b> " + estadoTexto + "<br>" +
                            "<b>🍽️ Incluye:</b><br>" +
                            listaHtml +
                            "<br><b>▲ Toca para contraer</b>";

            holder.tvDescripcion.setText(HtmlCompat.fromHtml(fichaHtml, HtmlCompat.FROM_HTML_MODE_COMPACT));

            holder.tvDescripcion.setOnTouchListener((v, event) -> {
                if (v.canScrollVertically(1) || v.canScrollVertically(-1)) {
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                    if ((event.getAction() & MotionEvent.ACTION_MASK) == MotionEvent.ACTION_UP) {
                        v.getParent().requestDisallowInterceptTouchEvent(false);
                    }
                }
                return false;
            });
        } else {
            holder.tvDescripcion.setMaxLines(2);
            holder.tvDescripcion.setEllipsize(TextUtils.TruncateAt.END);
            holder.tvDescripcion.setVerticalScrollBarEnabled(false);
            holder.tvDescripcion.setMovementMethod(null);
            holder.tvDescripcion.setOnTouchListener(null);
            holder.tvDescripcion.scrollTo(0, 0);

            String vistaPreviaHtml = "<b>⏱ ~" + minutos + " min</b> • " + descripcion + " <b>(▼ Ver detalles)</b>";
            holder.tvDescripcion.setText(HtmlCompat.fromHtml(vistaPreviaHtml, HtmlCompat.FROM_HTML_MODE_COMPACT));
        }

        if (platillo.getFoto_url() != null && !platillo.getFoto_url().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(platillo.getFoto_url())
                    .centerCrop()
                    .into(holder.ivFoto);
        }

        View.OnClickListener toggleDetalle = v -> {
            VibratorHelper.vibrarToque(v);
            if (expandidos.contains(clave)) {
                expandidos.remove(clave);
            } else {
                expandidos.add(clave);
            }
            notifyItemChanged(holder.getAdapterPosition());
        };

        holder.itemView.setOnClickListener(toggleDetalle);
        holder.tvDescripcion.setOnClickListener(toggleDetalle);

        holder.btnAgregar.setOnClickListener(v -> {
            if (!platillo.isDisponible()) return;
            VibratorHelper.vibrarToque(v);
            if (listener != null) {
                listener.onAgregarClick(platillo);
            }
        });
    }

    @Override
    public int getItemCount() {
        return listaPlatillos.size();
    }

    static class MenuViewHolder extends RecyclerView.ViewHolder {
        ImageView ivFoto;
        TextView tvNombre, tvDescripcion, tvPrecio;
        Button btnAgregar;

        public MenuViewHolder(@NonNull View itemView) {
            super(itemView);
            ivFoto = itemView.findViewById(R.id.ivFotoPlatillo);
            tvNombre = itemView.findViewById(R.id.tvNombrePlatillo);
            tvDescripcion = itemView.findViewById(R.id.tvDescripcionPlatillo);
            tvPrecio = itemView.findViewById(R.id.tvPrecioPlatillo);
            btnAgregar = itemView.findViewById(R.id.btnAgregarPlatillo);
        }
    }
}