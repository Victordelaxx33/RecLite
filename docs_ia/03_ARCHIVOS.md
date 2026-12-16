# 03 — Qué hace cada archivo

Código en `app/src/main/java/com/leo/grabapantalla/` (40 archivos .java), recursos en `app/src/main/assets/` y `res/`.

## Núcleo
| Archivo | Función |
|---|---|
| `MainActivity.java` (~4700 líneas) | Toda la interfaz principal (Grabar / Biblioteca / Ajustes), tutorial, diálogos, `ProfView` (tarjeta de perfil), `fillChips/addGroup` (ajustes), manejo de permisos, `onTrimMemory`/`onResume` (suelta y reconstruye la pantalla). |
| `RecorderService.java` | Servicio de grabación: orquesta cuenta atrás, `Pipe`, notificación, límites (tiempo, espacio, calor y batería baja) y estados estáticos. |
| `Pipe.java` | Motor de grabación (video/audio/escritor/muxer). |
| `Rescue.java` | Journal de rescate + verificación del MP4. |
| `Cfg.java` | Ajustes, clase de equipo, escalones de calidad, perfiles propios |
| `Bench.java` | Prueba de rendimiento del codificador. |
| `Diag.java` | Registro de diagnóstico pequeño (se envía con "Enviar informe"). |
| `Report.java` | Arma el informe de soporte (correo) con datos del teléfono. |

## Capturas
`ShotEngine` (una captura con ImageReader), `ShotService` (servicio breve), `Shots` (carpeta, copia a galería, miniaturas),
`ShotViewer` (visor con zoom), `ShotEditor` (dibujar/recortar), `EditView` (lienzo del editor, deshacer acotado), `ZoomView` (imagen con zoom),
`ShotUi` (piezas de interfaz compartidas del visor y editor).

## Bola flotante y accesos
`FloatService` (bola), `BallGlyph` (icono de la bola), `BallActivity` (diálogo de permiso invisible), `RecTile` (tile de ajustes rápidos).

## Video
`VideoPlayer` (reproductor a pantalla completa), `Trim` (recorte sin recodificar), `TrimEditor` (editor de recorte), `Media` (info/miniaturas de videos, copia a la galería y consulta «¿está en la galería?»), `VideoProvider` (ContentProvider).

## Actualizaciones
`Updater` (consulta de versiones y novedades), `Downloader` (descarga e instalación del APK), `DlBar` (barra de progreso).

## Interfaz propia (todo dibujado a mano)
`RecButton`, `Rings`, `Ambient`, `StorageRing`, `CountdownView`, `IconView` (iconos 24×24 con Canvas), `FlowLayout`, `Pill` (aviso inferior), `Fonts` (Nunito en assets/fonts), `Theme`, `Bg`.

## Idioma
`L` + `assets/lang.txt` (610+ filas es⇥en⇥pt).

## Otros archivos del proyecto
- `CAMBIOS.md` — historial (lo más nuevo arriba).
- `COMO_PUBLICAR_VERSION.md` — pasos para publicar un release en GitHub (el actualizador lo lee).
- `app/build.gradle` — release firmado con la clave **debug** y sin R8 (ver `05_INFORME_AUDITORIA.md`).
- `docs_ia/` — esta carpeta.
