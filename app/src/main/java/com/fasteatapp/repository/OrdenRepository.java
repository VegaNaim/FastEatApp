package com.fasteatapp.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.fasteatapp.model.CartItem;
import com.fasteatapp.model.Orden;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OrdenRepository {

    private final FirebaseFirestore db;
    private final MutableLiveData<List<Orden>> ordenesActivasLiveData;

    public OrdenRepository() {
        db = FirebaseFirestore.getInstance();
        ordenesActivasLiveData = new MutableLiveData<>();
        escucharOrdenesEnTiempoReal();
    }

    public interface OperacionCallback {
        void onExito(String ordenId);
        void onError(String mensaje);
    }

    public void crearOrden(Orden orden, OperacionCallback callback) {
        String idGenerado = db.collection("ordenes").document().getId();
        orden.setId(idGenerado);

        db.collection("ordenes").document(idGenerado)
                .set(orden)
                .addOnSuccessListener(unused -> callback.onExito(idGenerado))
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    private void escucharOrdenesEnTiempoReal() {
        db.collection("ordenes")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null) {
                        return;
                    }
                    List<Orden> lista = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        Orden orden = doc.toObject(Orden.class);
                        if (orden != null && !"entregado".equals(orden.getEstatus())) {
                            orden.setId(doc.getId());
                            lista.add(orden);
                        }
                    }
                    ordenesActivasLiveData.setValue(lista);
                });
    }

    // Sobrecarga compatible
    public void actualizarEstatusOrden(String ordenId, String nuevoEstatus) {
        db.collection("ordenes").document(ordenId)
                .update("estatus", nuevoEstatus);
    }

    // Inicia el reloj de preparación con base en el platillo más tardado de la orden
    public void actualizarEstatusOrden(Orden orden, String nuevoEstatus) {
        if (orden == null || orden.getId() == null) return;

        Map<String, Object> cambios = new HashMap<>();
        cambios.put("estatus", nuevoEstatus);

        if ("preparando".equals(nuevoEstatus)) {
            int maxMinutos = 5;
            if (orden.getItems() != null) {
                for (CartItem item : orden.getItems()) {
                    if (item.getTiempoPreparacion() > maxMinutos) {
                        maxMinutos = item.getTiempoPreparacion();
                    }
                }
                if (orden.getItems().size() > 1) {
                    maxMinutos += 2; // Margen adicional cuando hay múltiples platillos
                }
            }
            cambios.put("inicioPreparacionMillis", System.currentTimeMillis());
            cambios.put("tiempoEstimadoMinutos", maxMinutos);
        }

        db.collection("ordenes").document(orden.getId())
                .update(cambios);
    }

    public LiveData<List<Orden>> getOrdenesActivasLiveData() {
        return ordenesActivasLiveData;
    }
}