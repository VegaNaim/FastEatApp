# FastEat - Pedidos Anticipados para Cafetería

## 1. Título y Datos del Proyecto

| Campo | Información |
| :--- | :--- |
| **Nombre de la aplicación** | **FastEat - Pedidos Anticipados para Cafetería** (`com.fasteatapp`) |
| **PRD seleccionado** | **PRD 4: FastEat (Firestore, Storage, Geofencing, FCM)** |
| **Asignatura** | **Tópicos Avanzados de Programación (SCD-1027)** |
| **Institución** | **TecNM Campus Querétaro** |
| **Periodo** | **Agosto - Diciembre 2026** |
| **Versión de la app** | `1.912` (`versionCode = 12`, `minSdk = 24`, `targetSdk = 34`) |

### Datos del Estudiante

> *Completa los siguientes campos con tus datos académicos:*

- **Nombre completo:** `Naim Vega Ledesma`
- **Número de Control:** `24140676`
- **Grupo:** `6V`

---

## 2. Visión General y Roles

**FastEat** es una aplicación Android nativa orientada a agilizar los pedidos anticipados en la cafetería del campus universitario, reduciendo tiempos de espera y filas en mostrador. La aplicación sincroniza el catálogo y las órdenes en tiempo real mediante Cloud Firestore, valida que el estudiante se encuentre dentro del radio permitido del campus mediante GPS (Geofencing) antes de enviar un pedido y notifica automáticamente cada cambio de estado de la orden.

### Rol Estudiante
- **Consulta del catálogo en tiempo real:** Visualización de platillos desde Cloud Firestore con precio, categoría (`Todos`, `Desayunos`, `Comidas`, `Bebidas`), tiempo estimado de preparación, ficha expandible de ingredientes/detalles y estado de disponibilidad (`Disponible` / `Agotado`).
- **Gestión de carrito local:** Adición, eliminación de productos y cálculo automático del total a pagar mediante `MenuViewModel`.
- **Validación de proximidad por GPS:** Verificación obligatoria de ubicación mediante `GeofencingHelper` (`< 3.0 km` respecto al campus) y monitoreo de conectividad con `NetworkReceiver` antes de habilitar la confirmación del pedido.
- **Seguimiento en vivo de órdenes:** Vinculación local de los pedidos emitidos (`SharedPreferences`) para mostrar en tiempo real el avance de cada orden (`recibido` → `preparando` → `listo` → `entregado`) con tiempo restante estimado y alertas en notificaciones.

### Rol Cafetería / Cocina
- **Acceso protegido al panel de cocina:** Ingreso restringido desde `MainActivity` mediante contraseña de personal para abrir `CocinaActivity`.
- **Gestión de pedidos en tiempo real:** Visualización de comandas activas ordenadas cronológicamente y actualización de estatus (`recibido` → `preparando` → `listo` → `entregado`), calculando automáticamente el tiempo estimado de preparación al iniciar la orden y disparando notificación cuando el pedido está listo.
- **Gestión CRUD completa de platillos:** Alta de nuevos platillos con fotografía comprimida, edición de datos, cambio de disponibilidad (`Disponible` / `AGOTADO`), actualización de tiempos de preparación en `AgregarPlatilloActivity` y eliminación protegida mediante clave de autorización.

---

## 3. Matriz de Requisitos Técnicos

| Módulo Implementado | Tecnología / API Utilizada | Clases Reales del Proyecto |
| :--- | :--- | :--- |
| **Arquitectura MVVM + Repository** | `androidx.lifecycle` (`ViewModel`, `LiveData`, `MutableLiveData`) con patrón Repository | `MenuViewModel.java`, `OrdenViewModel.java`, `MenuRepository.java`, `OrdenRepository.java` |
| **Persistencia NoSQL y Almacenamiento** | Cloud Firestore (`addSnapshotListener` en tiempo real y caché offline), compresión JPEG a Base64 (`500 px` ancho máx., calidad `65%`) almacenada en Firestore (con dependencias `firebase-storage` y `glide` en `app/build.gradle.kts`), y `SharedPreferences` (`fasteat_prefs`) para vincular órdenes locales (`ordenes_emitidas_ids`) y nombre del estudiante | `MenuRepository.java`, `OrdenRepository.java`, `MenuItem.java`, `Orden.java`, `CartItem.java`, `MenuActivity.java`, `CarritoActivity.java`, `MenuAdapter.java` |
| **Ubicación / GPS (Geofencing)** | Google Play Services Location (`FusedLocationProviderClient`, `Priority.PRIORITY_HIGH_ACCURACY`, `Location.distanceBetween`) validando un radio máximo de `3000.0 m` (`3 km`) respecto al campus (`20.5936, -100.4098`) y permisos `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | `GeofencingHelper.java`, `CarritoActivity.java`, `MainActivity.java` |
| **Notificaciones Push y Locales** | Firebase Cloud Messaging (`FirebaseMessagingService`, `FirebaseMessaging.getInstance().getToken()`), `NotificationChannel` (`fasteat_pedidos_live_channel`), barra de progreso en vivo por estatus y permiso `POST_NOTIFICATIONS` para Android 13+ (API 33+) | `FastEatMessagingService.java`, `CarritoActivity.java`, `MenuActivity.java`, `CocinaActivity.java`, `MainActivity.java` |
| **Hardware, Red y UI Adaptativa** | `BroadcastReceiver` (`ConnectivityManager`) para monitoreo de red en tiempo real, `Vibrator` / `VibratorManager` para retroalimentación háptica (`VIBRATE`), diálogos/avisos con `AvisoHelper` y temas adaptativos Claro / Oscuro (`values` y `values-night`) | `NetworkReceiver.java`, `VibratorHelper.java`, `AvisoHelper.java`, `res/values/themes.xml`, `res/values-night/themes.xml`, `res/values/colors.xml`, `res/values-night/colors.xml` |

### Estructura de Paquetes (`com.fasteatapp`)

- `model/`: `MenuItem.java`, `CartItem.java`, `Orden.java`
- `repository/`: `MenuRepository.java`, `OrdenRepository.java`
- `viewmodel/`: `MenuViewModel.java`, `OrdenViewModel.java`
- `ui/`: `MainActivity.java`
- `ui/estudiante/`: `MenuActivity.java`, `MenuAdapter.java`, `CarritoActivity.java`
- `ui/cafeteria/`: `CocinaActivity.java`, `OrdenesAdapter.java`, `AgregarPlatilloActivity.java`
- `service/`: `FastEatMessagingService.java`
- `utils/`: `GeofencingHelper.java`, `NetworkReceiver.java`, `VibratorHelper.java`, `AvisoHelper.java`

---

## 4. Demostración Visual

> *Reemplaza los marcadores de posición con las capturas obtenidas desde el emulador AVD o dispositivo físico.*

| Pantalla | Descripción | Captura de Pantalla |
| :--- | :--- | :--- |
| **Inicio / Selector de Rol** | Pantalla principal (`MainActivity`) con acceso directo para Estudiante y acceso con clave para Cafetería. | `![Inicio - Selector de Rol](docs/screenshots/01_inicio_selector_rol.png)` |
| **Menú del Estudiante** | Catálogo en tiempo real (`MenuActivity`) con filtros por categoría, estado de disponibilidad, tiempo estimado y banner de seguimiento. | `![Menú del Estudiante](docs/screenshots/02_menu_estudiante.png)` |
| **Carrito con Validación GPS** | Resumen de productos (`CarritoActivity`), campo de nombre/control y validación de distancia `< 3.0 km` con `GeofencingHelper`. | `![Carrito con Validación GPS](docs/screenshots/03_carrito_gps.png)` |
| **Panel de Cocina** | Listado de órdenes activas (`CocinaActivity`) con cambio de estatus y botones CRUD de platillos (`AgregarPlatilloActivity`). | `![Panel de Cocina](docs/screenshots/04_panel_cocina.png)` |
| **Notificación de Pedido Listo** | Notificación en vivo generada por `FastEatMessagingService` indicando que el pedido está listo para recoger en caja. | `![Notificación de Pedido Listo](docs/screenshots/05_notificacion_listo.png)` |

---

## 5. Instrucciones de Compilación y Ejecución

### Prerrequisitos
- **IDE:** Android Studio Ladybug o superior.
- **JDK:** Java 17 (para Gradle / Android Studio; `compileOptions` configurado a Java 8).
- **SDK de Android:** `compileSdk = 34`, `targetSdk = 34`, `minSdk = 24` (Android 8.0+ / Android 7.0+ compatible con `minSdk 24`, recomendado Android 8.0+ para canales de notificación).
- **Dispositivo / Emulador:** Emulador AVD o dispositivo físico con **conexión a Internet** y **GPS activo**.

### Pasos de Instalación
1. **Clonar el repositorio:**
   ```bash
   git clone https://github.com/VegaNaim/FastEatApp.git
   cd FastEatApp
   ```
2. **Abrir el proyecto en Android Studio:**
   - Selecciona **File > Open** y elige la carpeta raíz `FastEatApp`.
3. **Configurar Firebase (`google-services.json`):**
   - Descarga tu archivo `google-services.json` desde **Firebase Console** (con Cloud Firestore y Firebase Cloud Messaging habilitados para el paquete `com.fasteatapp`).
   - Coloca el archivo en la ruta:
     ```text
     app/google-services.json
     ```
4. **Sincronizar con Gradle:**
   - Haz clic en **Sync Project with Gradle Files** y espera a que se resuelvan las dependencias declaradas en `app/build.gradle.kts`.
5. **Ejecutar la aplicación:**
   - Presiona **Run (`Shift + F10`)** en Android Studio seleccionando un emulador AVD o dispositivo físico conectado.
   - **Alternativa (APK precompilado):** También puedes instalar directamente el archivo incluido en el repositorio:
     ```bash
     adb install apk/app-debug.apk
     ```

---

## 6. Ejecución de Pruebas

El proyecto cuenta con suites de pruebas configuradas en `app/src/test/` (`ExampleUnitTest.java`, JUnit 4) y `app/src/androidTest/` (`ExampleInstrumentedTest.java`, AndroidX JUnit + Espresso).

- **Pruebas unitarias locales (JUnit 4):**
  ```bash
  ./gradlew test
  ```
- **Pruebas de interfaz automatizadas / instrumentadas (Espresso):**
  *(Requiere un emulador AVD encendido o un dispositivo físico conectado por ADB)*
  ```bash
  ./gradlew connectedDebugAndroidTest
  ```

---

## 7. Cuentas de Prueba (Demo Accounts)

Los accesos configurados directamente en el código fuente (`MainActivity.java` y `CocinaActivity.java`) son los siguientes:

| Rol / Acción | Método de Acceso | Credencial / Clave Real | Referencia en Código |
| :--- | :--- | :--- | :--- |
| **Rol Estudiante** | Acceso directo sin registro ni contraseña; al confirmar orden se solicita nombre o número de control | *Sin contraseña* | `MainActivity.java`, `CarritoActivity.java` |
| **Rol Cafetería (Panel de Cocina)** | Botón de acceso para personal en pantalla principal | `ITQ2026` | `MainActivity.java` (`CLAVE_CAFETERIA`) |
| **Autorización para Eliminar Platillos** | Diálogo de confirmación al eliminar un platillo desde cocina | `ITQ2026` | `CocinaActivity.java` (`CLAVE_ELIMINACION`) |