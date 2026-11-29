package com.fasteatapp.ui.cafeteria;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.fasteatapp.R;
import com.fasteatapp.model.CartItem;
import com.fasteatapp.model.Orden;
import com.fasteatapp.utils.VibratorHelper;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class OrdenesAdapter extends RecyclerView.Adapter<OrdenesAdapter.OrdenViewHolder> {

    private List<Orden> listaOrdenes = new ArrayList<>();
    private final OnCambiarEstatusListener listener;

    public interface OnCambiarEstatusListener {
        void onAvanzarEstatus(Orden orden, String siguienteEstatus);
    }

    public OrdenesAdapter(OnCambiarEstatusListener listener) {
        this.listener = listener;
    }

    public void actualizarOrdenes(List<Orden> nuevasOrdenes) {
        this.listaOrdenes = nuevasOrdenes != null ? nuevasOrdenes : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public OrdenViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_orden, parent, false);
        return new OrdenViewHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull OrdenViewHolder holder, int position) {
        Orden orden = listaOrdenes.get(position);

        String folioCorto = (orden.getId() != null && orden.getId().length() >= 6)
                ? orden.getId().substring(0, 6).toUpperCase()
                : "000000";

        String cliente = (orden.getUsuario_id() != null && !orden.getUsuario_id().trim().isEmpty())
                ? orden.getUsuario_id().trim()
                : "Estudiante";

        holder.tvFolio.setText("Orden #" + folioCorto + " — " + cliente);

        String estatusActual = orden.getEstatus() != null ? orden.getEstatus() : "recibido";
        holder.tvEstatus.setText(estatusActual.toUpperCase());

        // Armar lista de platillos de la comanda
        StringBuilder detalle = new StringBuilder();
        if (orden.getItems() != null) {
            for (CartItem item : orden.getItems()) {
                detalle.append(String.format(
                        Locale.getDefault(),
                        "• %dx %s\n",
                        item.getCantidad(),
                        item.getNombre()
                ));
            }
        }
        holder.tvDetalle.setText(detalle.toString().trim());
        holder.tvTotal.setText(String.format(Locale.getDefault(), "Total: $%.2f", orden.getTotal()));

        // Configurar flujo de estados: recibido -> preparando -> listo -> entregado
        final String siguienteEstatus;
        switch (estatusActual) {
            case "recibido":
                holder.tvEstatus.setBackgroundColor(Color.parseColor("#FF6600"));
                holder.btnAvanzar.setText("Pasar a: PREPARANDO");
                siguienteEstatus = "preparando";
                break;
            case "preparando":
                holder.tvEstatus.setBackgroundColor(Color.parseColor("#2563EB"));
                holder.btnAvanzar.setText("Marcar como: LISTO PARA RECOGER");
                siguienteEstatus = "listo";
                break;
            case "listo":
            default:
                holder.tvEstatus.setBackgroundColor(Color.parseColor("#16A34A"));
                holder.btnAvanzar.setText("Confirmar: ENTREGADO");
                siguienteEstatus = "entregado";
                break;
        }

        holder.btnAvanzar.setOnClickListener(v -> {
            VibratorHelper.vibrarToque(v);
            if (listener != null) {
                listener.onAvanzarEstatus(orden, siguienteEstatus);
            }
        });
    }

    @Override
    public int getItemCount() {
        return listaOrdenes.size();
    }

    static class OrdenViewHolder extends RecyclerView.ViewHolder {
        TextView tvFolio, tvEstatus, tvDetalle, tvTotal;
        MaterialButton btnAvanzar;

        public OrdenViewHolder(@NonNull View itemView) {
            super(itemView);
            tvFolio = itemView.findViewById(R.id.tvFolioOrden);
            tvEstatus = itemView.findViewById(R.id.tvEstatusOrden);
            tvDetalle = itemView.findViewById(R.id.tvDetalleProductosOrden);
            tvTotal = itemView.findViewById(R.id.tvTotalOrden);
            btnAvanzar = itemView.findViewById(R.id.btnAvanzarEstatus);
        }
    }
}