# 01 — Arquitectura

## Piezas de Android (AndroidManifest.xml)
| Pieza | Clase | Notas |
|---|---|---|
| Activity principal (exportada, singleTask) | `MainActivity` | Toda la interfaz principal: Grabar, Biblioteca, Ajustes, tutorial, diálogos. Acepta el extra `gp.rec` de otras apps (el sistema igual pide permiso de captura). |
| Servicio en primer plano `mediaProjection` | `RecorderService` | Dueño de la grabación. Estado en estáticos `recording / paused / starting / finishing`. Avisa con `fire()` (callback `onChange` + `FloatService.poke()`). |
| Servicio de la bola | `FloatService` | Ventana superpuesta (TYPE_APPLICATION_OVERLAY). Estados `M_HIDDEN / M_BALL / M_OPEN / M_PEEK`. Reloj interno `tick` + `poke()`. |
| Servicio breve `mediaProjection` | `ShotService` | Toma UNA captura cuando no se graba y se apaga solo. |
| Activity invisible | `BallActivity` | Muestra el diálogo de permiso del sistema encima del juego para empezar desde la bola. |
| Visor / editor de capturas | `ShotViewer`, `ShotEditor` | Activities no exportadas. |
| Tile de ajustes rápidos | `RecTile` | Grabar / detener desde el panel. |
| ContentProvider no exportado | `VideoProvider` | Entrega videos, capturas y el APK del actualizador por `content://com.leo.grabapantalla.files/…` con permiso temporal. |

Permisos: INTERNET (solo actualizador), REQUEST_INSTALL_PACKAGES, RECORD_AUDIO, FOREGROUND_SERVICE(+MEDIA_PROJECTION),
SYSTEM_ALERT_WINDOW (bola), POST_NOTIFICATIONS, REQUEST_IGNORE_BATTERY_OPTIMIZATIONS. `usesCleartextTraffic=false`.

## Flujo de una grabación
1. El usuario toca Grabar (botón de `MainActivity`, bola, tile o intent `gp.rec`).
2. Android muestra el aviso de MediaProjection → el resultado llega a `RecorderService`.
3. `RecorderService` lee los ajustes (`Cfg`), arma `Pipe.Params`, hace cuenta atrás (`CountdownView`) si está activada y arranca `Pipe`.
4. `Pipe` abre el codificador de video (superficie de entrada ← VirtualDisplay), el audio (AudioRecord → AAC) y el muxer MP4.
   Con "Copia de rescate" activa, `Rescue.Journal` guarda además los cuadros ya codificados en bruto.
5. Al parar: `Pipe` cierra el MP4; `Rescue.verify` comprueba que se reproduce; si falló, se reconstruye desde el journal.
6. `MainActivity` (si está viva) se entera por `onChange` y refresca la biblioteca.

## Hilos
- **Hilo principal**: interfaz, `FloatService.tick`, `RecorderService.fire`.
- `rl-video` (Pipe): saca cuadros del codificador y los mete en la cola del escritor.
- `rl-audio` (Pipe, `AudioPart`): AudioRecord → AAC → cola.
- `rl-write` (Pipe): único que escribe al MP4 (y al journal). Prioridad de primer plano. Búferes en pool acotado.
- `rl-shotimg` (ShotEngine): HandlerThread del ImageReader de capturas; vive solo durante una captura.
- Hilos efímeros: `Downloader.work`, `Updater` (consulta de versiones), `Trim`, `Bench`, miniaturas (`Media`/`Shots`).

## Memoria: dónde vive cada cosa
- `Media.CACHE` (miniaturas de videos): LruCache por **bytes** (2,5 MB).
- `Shots.CACHE` (miniaturas de capturas): LruCache por **bytes** (4 MB).
- Pantalla principal: al ocultarse la app (`onTrimMemory ≥ UI_HIDDEN`) `MainActivity` **suelta toda la página** (vistas, tarjetas, referencias)
  y la reconstruye en `onResume` con el mismo scroll (`libDropped`, `dropScroll`).
- `ShotViewer` decodifica como máximo ~6 MP; `ShotEditor` igual. `EditView` guarda como mucho 3 recortes para deshacer.
- `ShotEngine` no deja nada vivo entre capturas.
- La bola mantiene sus ventanas (`root` y la ventana de menú de 1×1 px) mientras el servicio vive; eso es RAM de gráficos del sistema, no de Java.

## Idiomas y tema
- `L`: el español es la llave. `assets/lang.txt` (es⇥en⇥pt, separado por TAB) se carga solo si el idioma no es español.
  `L.LT` (TextView propio) traduce solo; textos compuestos se traducen por fragmentos de ≥5 letras.
- `Theme`: paleta Material 3; índice 0 = Material You automático (colores del sistema en Android 12+, del fondo de pantalla en 8.1–11).
  `Theme.REC` es el rojo de grabación.
