package com.fasteatapp.repository;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.fasteatapp.model.MenuItem;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MenuRepository {

    private final FirebaseFirestore db;
    private final MutableLiveData<List<MenuItem>> menuLiveData;

    public interface SubidaPlatilloCallback {
        void onProgreso(int porcentaje);
        void onExito();
        void onError(String mensaje);
    }

    public MenuRepository() {
        db = FirebaseFirestore.getInstance();
        menuLiveData = new MutableLiveData<>();
        escucharMenuEnTiempoReal();
    }

    private void escucharMenuEnTiempoReal() {
        db.collection("menu_items")
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null) {
                        return;
                    }
                    List<MenuItem> lista = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        MenuItem item = doc.toObject(MenuItem.class);
                        if (item != null) {
                            item.setId(doc.getId());
                            lista.add(item);
                        }
                    }
                    menuLiveData.setValue(lista);
                });
    }

    private String comprimirImagenABase64(Context context, Uri imagenUri) throws Exception {
        InputStream inputStream = context.getContentResolver().openInputStream(imagenUri);
        Bitmap original = BitmapFactory.decodeStream(inputStream);
        if (inputStream != null) inputStream.close();
        if (original == null) throw new Exception("No se pudo leer la imagen seleccionada");

        int maxAncho = 500;
        int ancho = original.getWidth();
        int alto = original.getHeight();
        if (ancho > maxAncho) {
            alto = (alto * maxAncho) / ancho;
            ancho = maxAncho;
        }
        Bitmap redimensionada = Bitmap.createScaledBitmap(original, ancho, alto, true);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        redimensionada.compress(Bitmap.CompressFormat.JPEG, 65, baos);
        byte[] bytes = baos.toByteArray();
        return "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP);
    }

    // Sobrecarga compatible (asigna 10 min por defecto)
    public void subirPlatilloConFoto(Context context, Uri imagenUri, String nombre, String descripcion, double precio, String categoria, SubidaPlatilloCallback callback) {
        subirPlatilloConFoto(context, imagenUri, nombre, descripcion, precio, categoria, 10, callback);
    }

    public void subirPlatilloConFoto(Context context, Uri imagenUri, String nombre, String descripcion, double precio, String categoria, int tiempoPreparacion, SubidaPlatilloCallback callback) {
        try {
            callback.onProgreso(40);
            String imagenBase64 = comprimirImagenABase64(context, imagenUri);
            callback.onProgreso(80);

            String idDoc = db.collection("menu_items").document().getId();
            MenuItem nuevoPlatillo = new MenuItem(
                    idDoc,
                    nombre,
                    descripcion,
                    precio,
                    imagenBase64,
                    true,
                    categoria,
                    tiempoPreparacion
            );

            db.collection("menu_items").document(idDoc)
                    .set(nuevoPlatillo)
                    .addOnSuccessListener(unused -> {
                        callback.onProgreso(100);
                        callback.onExito();
                    })
                    .addOnFailureListener(e -> callback.onError("Error en Firestore: " + e.getMessage()));
        } catch (Exception e) {
            callback.onError("Error al procesar imagen: " + e.getMessage());
        }
    }

    // Sobrecarga compatible (asigna 10 min por defecto)
    public void actualizarPlatillo(Context context, String idPlatillo, Uri nuevaImagenUri, String urlImagenActual, String nombre, String descripcion, double precio, String categoria, boolean disponible, SubidaPlatilloCallback callback) {
        actualizarPlatillo(context, idPlatillo, nuevaImagenUri, urlImagenActual, nombre, descripcion, precio, categoria, 10, disponible, callback);
    }

    public void actualizarPlatillo(Context context, String idPlatillo, Uri nuevaImagenUri, String urlImagenActual, String nombre, String descripcion, double precio, String categoria, int tiempoPreparacion, boolean disponible, SubidaPlatilloCallback callback) {
        try {
            String fotoFinal = urlImagenActual;
            if (nuevaImagenUri != null) {
                callback.onProgreso(50);
                fotoFinal = comprimirImagenABase64(context, nuevaImagenUri);
            }
            callback.onProgreso(85);

            Map<String, Object> cambios = new HashMap<>();
            cambios.put("nombre", nombre);
            cambios.put("descripcion", descripcion);
            cambios.put("precio", precio);
            cambios.put("categoria", categoria);
            cambios.put("tiempoPreparacion", tiempoPreparacion > 0 ? tiempoPreparacion : 10);
            cambios.put("foto_url", fotoFinal);
            cambios.put("disponible", disponible);

            db.collection("menu_items").document(idPlatillo)
                    .update(cambios)
                    .addOnSuccessListener(unused -> {
                        callback.onProgreso(100);
                        callback.onExito();
                    })
                    .addOnFailureListener(e -> callback.onError("Error al actualizar en Firestore: " + e.getMessage()));
        } catch (Exception e) {
            callback.onError("Error al procesar nueva imagen: " + e.getMessage());
        }
    }

    public void eliminarPlatillo(String idPlatillo, SubidaPlatilloCallback callback) {
        db.collection("menu_items").document(idPlatillo)
                .delete()
                .addOnSuccessListener(unused -> callback.onExito())
                .addOnFailureListener(e -> callback.onError("Error al eliminar platillo: " + e.getMessage()));
    }

    public LiveData<List<MenuItem>> getMenuLiveData() {
        return menuLiveData;
    }
}