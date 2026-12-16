# 02 — Motores por dentro

## Pipe.java — motor de grabación propio (≈920 líneas)
Reemplaza a MediaRecorder. Piezas:
- **Video**: `MediaCodec` H.264/H.265 con superficie de entrada. La pantalla va directo al codificador (sin copias). Intervalo de cuadro clave
  de 1 s (no bajo) — **no cambiar**: el editor de recorte (`Trim`/`TrimEditor`) corta en cuadros clave sin recodificar.
- **Audio**: `AudioPart` (hilo `rl-audio`, bloques de 2048 cuadros): AudioRecord (sonido interno vía MediaProjection y/o micrófono) → mezcla → AAC.
- **Escritor** (`rl-write`): una cola de `Pend` (muestras con su búfer del pool). Único hilo que llama a `MediaMuxer.writeSampleData`
  (`put()`), con un `ByteBuffer` envoltorio **reutilizado** (`wrapBuf`; antes se creaba uno por muestra). Si fallan 40 escrituras seguidas
  se detiene y se guarda lo que haya (`fatalFired`).
- **Pool de búferes**: tope de 8 MB (4 MB en gama baja). Reutilizado: cero basura por cuadro.
- **Contrapresión**: si el escritor se atrasa, el hilo de video puede esperar hasta ~2 s antes de soltar; es el punto sensible ante discos lentos.
- **Sincronía A/V**: `Ts` (línea 911) normaliza marcas de tiempo; sin cuadros B (Android 10+) para que los pts salgan en orden.
- **Rescue.Journal** (opcional): copia en bruto en paralelo. Duplica las escrituras a disco mientras se graba (por eso existe el ajuste "Copia de rescate").

## Rescue.java — salvavidas
- `Journal`: archivo en bruto de muestras codificadas + índice. Si la app muere o `MediaMuxer.stop()` falla, se reconstruye un MP4 nuevo.
- `verify`: abre el MP4 recién guardado y comprueba duración/pistas; si no se puede reproducir, dispara la reparación.

## ShotEngine.java / ShotService.java — capturas
Una captura = crear VirtualDisplay con `ImageReader`, esperar el primer cuadro, guardarlo y soltar todo. Sin accesibilidad.
Cero RAM y CPU en reposo. Si se está grabando, la captura se pide al `RecorderService`; si no, a `ShotService` (servicio de segundos).

## Bench.java — prueba de rendimiento
Sin permisos ni grabar: codifica unos segundos de imagen animada con el MISMO codificador y mide cuadros/retraso por escalón de `Cfg.LADDER`.
Con eso arma un **perfil personalizado** ("Mis perfiles"). En gama baja arranca más abajo y deja margen (menos bitrate y búfer).

## Cfg.java — ajustes, clase de equipo y perfiles
- Claves (`KEYS`): res, fps3, buf, cod2, aud, cnt, lim, gal, thm, amo, ori, brm, siz, pro, mod (índices `RES_I, FPS_I, BUF_I, COD_I, AUD_I, CNT_I, LIM_I, …`).
- `deviceClass(c)` ⇒ 0..4 (Entrada, Básica, Media, Alta, Premium) según RAM, núcleos, CPU/SoC y codificador por hardware. `highEnd(c)` = clase ≥ 3.
- `LADDER`: escalones de calidad (res, fps, buf, cod, bitrate) usados por presets y por Bench. `recommendedLevel(c)` según la clase.
- `Cfg.dir()` recuerda la carpeta de grabaciones.

## FloatService.java — bola flotante
- Una ventana overlay (`root`) con la burbuja y 4 botones en arco (pausar, grabar/detener, captura, quitar). Otra ventana para el menú, creada **debajo** de la bola (se deja creada a propósito: si se creara después quedaría encima y taparía los toques de la bola). Con el menú cerrado es de 1×1 px y `alpha 0`, para que el sistema no la componga (una capa menos sobre el juego). `updRoot()/updMenu()` solo llaman al sistema si algo cambió.
- Modos: `M_HIDDEN` (escondida), `M_BALL`, `M_OPEN` (menú abierto), `M_PEEK` (asoma del borde). "Ocultar la bola mientras grabo" evita que salga en el video.
- **Reloj**: `tick` se reprograma con `nextTick()`: 500 ms justo tras tocar (`fast`), 1 s si graba / captura / está abierta, 5 s en reposo o con la app visible,
  15 s con pantalla apagada, 3 s grabando con la bola escondida (el reloj del segundo ya no despierta la bola: solo `poke()` en cambios de estado). **`FloatService.poke()`** (llamado desde `RecorderService.fire()`) fuerza una revisión inmediata, así los cambios se ven al instante sin sondeo rápido.
- Arrastre: solo se llama a `updateViewLayout` si la posición cambió; el cronómetro no cambia el tamaño de texto cada segundo.

## RecButton / Rings / StorageRing / DlBar / CountdownView — vistas propias
Todo animado por propiedades o con un solo reloj (Choreographer en la cuenta atrás). `RecButton`: el anillo corre a ~30 fps solo en modo listo/grabando; **en pausa no anima**.

## L.java — idiomas
Ver `01_ARQUITECTURA.md`. Cache de traducciones (LruCache por cantidad), lista de fragmentos ordenada de largo a corto.
**Regla:** cualquier cadena nueva visible ⇒ fila con 3 columnas separadas por TAB en `assets/lang.txt`.

## Theme.java / Bg.java — tema
Material You automático o paleta fija; el fondo es un color liso que solo se funde ~0,5 s al cambiar de tema. El color del fondo de pantalla (Android 8.1–11) se consulta como máximo cada 10 s.

## Updater.java / Downloader.java — actualizaciones (GitHub Releases)
- `Updater.get`: solo https, respuesta máx. 4 MB; lee `releases?per_page=10`, compara versiones, muestra novedades.
- `Downloader`: descarga el APK **solo desde github.com / *.github.com / *.githubusercontent.com por https**, revisando cada redirección (`trustedUrl`),
  comprueba espacio, tamaño, paquete, versionCode mayor y **misma firma que la app instalada** (`sameSigner`; si no se puede verificar no bloquea).
  Es estático a propósito: sobrevive a recrear la pantalla. El instalador lo abre Android (siempre pide confirmación).

## Trim / TrimEditor — recorte sin recodificar
Copia muestras entre cuadros clave. El inicio se ajusta al cuadro clave más cercano para que lo que ves es lo que se guarda.

## Media / Shots — miniaturas y archivos
Caches de miniaturas acotadas por bytes. `Media.Info` guarda duración, tamaño y miniatura de cada video.
