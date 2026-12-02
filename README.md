# TeqRuta - Gestión de Traslados Técnicos (TEQMED SpA)

## Información del Proyecto

- **Asignatura:** Desarrollo de Aplicaciones Móviles (DSY1105)
- **Estudiante:** Cristóbal Millar
- **Evaluación:** Parcial 4 y Evaluación Final Transversal (EFT)

## Descripción

Aplicación móvil nativa desarrollada en **Kotlin** y **Jetpack Compose** bajo arquitectura **MVVM** para registrar y auditar traslados en terreno del personal técnico de **TEQMED SpA**. Combina persistencia local **Offline-First** (Room / SQLite) con sincronización CRUD en tiempo real hacia un microservicio **Spring Boot + H2** y consulta meteorológica en ruta mediante la API externa **Open-Meteo**.

## Funcionalidades Implementadas

1. **Persistencia Local Offline-First (Room Database):** Almacenamiento local de kilometraje, fecha, coordenadas y evidencia fotográfica (`viajes_db`).
2. **Recursos Nativos:**
   - **GPS (Ubicación):** Captura de coordenadas geográficas en tiempo real.
   - **Cámara:** Captura de evidencia fotográfica del odómetro del vehículo.
3. **Gestión de Estado (MVVM) y Cálculo Reactivo:** Separación desacoplada entre la lógica de validación y los componentes de UI (`StateFlow`), con cálculo automático de viático operativo ($350 CLP/km).
4. **Formularios Validados y Animaciones:** Retroalimentación visual inmediata ante errores y transiciones mediante `AnimatedVisibility`.
5. **Integración con Microservicio Backend (Spring Boot + H2):** Sincronización completa (`GET`, `POST`, `PUT`, `DELETE`) para registro, aprobación y eliminación de traslados en servidor.
6. **Consumo de API Externa (Open-Meteo):** Consulta automática de temperatura y velocidad del viento según coordenadas GPS capturadas, con manejo de resiliencia en modo offline.

## Endpoints del Microservicio Spring Boot (`http://localhost:8081`)

| Método   | Endpoint           | Descripción                                                                     |
| :------- | :----------------- | :------------------------------------------------------------------------------ |
| `GET`    | `/api/viajes`      | Obtiene el listado completo de traslados almacenados en H2.                     |
| `POST`   | `/api/viajes`      | Registra un nuevo traslado con odómetro, GPS, viático estimado y clima en ruta. |
| `PUT`    | `/api/viajes/{id}` | Actualiza el estado de un traslado existente (`REGISTRADO` a `APROBADO`).       |
| `DELETE` | `/api/viajes/{id}` | Elimina un registro de traslado por su ID.                                      |

## http://localhost:8081/api/viajes

## Pruebas Unitarias (JUnit 4 + MockK)

Suite de **6 pruebas unitarias** ejecutadas en `app/src/test/java/com/example/teqruta/ViajeViewModelTest.kt` (`./gradlew testDebugUnitTest`):

- Validación de odómetro vacío, negativo o inválido.
- Bloqueo de guardado y marcación de errores ante formulario incompleto.
- Consumo exitoso de API externa Open-Meteo al capturar ubicación GPS.
- Activación de modo offline ante fallo de red en API externa sin bloquear el flujo.
- Persistencia local en Room + sincronización `POST` con Spring Boot.
- Actualización de estado (`PUT`) y eliminación (`DELETE`) en el microservicio.

## Empaquetado y Firma Digital (`release`)

- **APK Firmado:** `app-release.apk`
- **Keystore:** `teqruta-release.jks` (Alias: `teqruta_key`)
- **Configuración:** Definida en `signingConfigs.release` dentro de `app/build.gradle.kts`.

## Requisitos y Pasos de Ejecución

- Android Studio Jellyfish / Koala o superior (JDK 17).
- Dispositivo o Emulador con Android 8.0 (API 26) o superior, con GPS y cámara habilitados.
- **Backend:** Ejecutar el microservicio Spring Boot en el puerto `8081` (`./mvnw spring-boot:run`). La app Android se conecta mediante `http://10.0.2.2:8081/`.
