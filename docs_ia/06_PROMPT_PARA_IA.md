# 06 — Prompt largo para otra IA (trabajo que queda)

Copia todo lo que está debajo de la línea y pégalo a la IA, junto con el proyecto completo (incluida la carpeta `docs_ia/`).

---

Eres un ingeniero Android senior. Trabajas en **RecLite / GrabaPantalla** (`com.leo.grabapantalla`), una grabadora de pantalla en Java puro, sin AndroidX ni librerías externas, con toda la interfaz dibujada por código. Antes de tocar nada, lee `docs_ia/00_LEEME_PRIMERO.md` y los demás archivos de `docs_ia/` en orden. Contienen la arquitectura, los motores, las reglas y el informe de la última auditoría.

## Contexto
El dueño (Victor, habla español informal; responde SIEMPRE en español sencillo) quiere que la app consuma menos RAM (hoy ≈80 MB en primer plano; meta ≈40 MB), tenga menos input lag, menos caídas de FPS al grabar y una bola flotante más ligera, **sin cambiar nada visual** (o nada perceptible) y **sin agregar funciones nuevas**. Si una función está incompleta, se mejora, no se reemplaza. Ya se aplicó un parche (ver `05_INFORME_AUDITORIA.md`). Ese parche **no se compiló ni se midió**.

## Reglas inquebrantables
1. No funciones nuevas. No cambios visuales.
2. No cambiar el intervalo de cuadro clave de 1 s en `Pipe` (el recorte sin recodificar depende de él).
3. No cambiar el orden/creación de las ventanas de `FloatService` (la ventana 1×1 del menú se deja permanente).
4. Texto visible nuevo ⇒ fila es⇥en⇥pt (TAB) en `assets/lang.txt`. Verifica `awk -F'\t' 'NF!=3' assets/lang.txt`.
5. Java 8, minSdk 21: protege APIs nuevas con `Build.VERSION.SDK_INT`. Cero librerías.
6. Cambios pequeños y revisables. Nada de reescribir archivos enteros. Anota en `CAMBIOS.md` (arriba).
7. Si no puedes compilar o medir, dilo. Nunca inventes cifras de RAM, FPS o latencia.

## Tareas (en este orden)
### 1. Compilar y arreglar
Compila el proyecto (`./gradlew assembleDebug`). Corrige cualquier error de compilación que haya dejado el parche anterior (se tocaron:
`Cfg, MainActivity, Media, Shots, RecButton, FloatService, RecorderService, Pipe, Downloader, Updater, EditView, ShotViewer, ShotEditor,
VideoPlayer, AndroidManifest.xml, lang.txt`). Lista cada corrección.

### 2. Medir RAM antes/después (con teléfono o emulador)
Sigue `07_MEDIR_RAM.md`. Entrega una tabla con TOTAL PSS, Java Heap, Native Heap y Graphics por escenario. Si no hay dispositivo, dilo y no estimes.
Después, busca lo que más pese **según la medición** y propón/aplica reducciones seguras. Candidatos:
- Qué retiene memoria cuando `MainActivity` está en segundo plano y la bola activa.
- `Graphics`: tamaño de las ventanas de `FloatService` (`root` y menú 1×1), capas de hardware (`LAYER_TYPE_HARDWARE`) que sobren, bitmaps de iconos/fondos.
- `Fonts` (4 TTF cargados siempre): ¿se pueden cargar solo los pesos usados en la pantalla visible?
- `Media`/`Shots`: decodificaciones de miniaturas con `inSampleSize` y `RGB_565` donde no se note.
- `L`: la cache y la lista de fragmentos cuando el idioma no es español.

### 3. Rendimiento y FPS de la grabación (`Pipe`, `RecorderService`)
Con Systrace/Perfetto o `dumpsys gfxinfo`, busca por qué bajan los FPS al grabar juegos:
- Cola del escritor y contrapresión (hasta ~2 s de espera del hilo de video): ¿conviene soltar cuadros no clave en vez de bloquear? Mide antes de cambiar.
- Impacto de `Rescue.Journal` (doble escritura a disco): compara con y sin la "Copia de rescate" en gama baja.
- Prioridades de hilos (`rl-video`, `rl-audio`, `rl-write`), tamaños de búfer de audio, bitrate/`KEY_PRIORITY`/`KEY_LATENCY` del codificador según clase de equipo (`Cfg.deviceClass`).
- Revisa que `FloatService.poke()` no cause ráfagas de revisiones cuando `RecorderService.fire()` se llama muchas veces seguidas (si pasa, agrupa con `removeCallbacks`).

### 4. Input lag de la interfaz
- Revisa en `MainActivity` todo lo que se hace en el hilo principal al abrir pantallas (listados de archivos, `Media.info`, decodificado de miniaturas, `calcSig`). Pasa a segundo plano lo que pueda bloquear > 8 ms.
- Revisa las animaciones: usa `ViewPropertyAnimator`/capa de hardware solo durante la animación.
- Revisa `onDraw` de las vistas propias (`RecButton`, `StorageRing`, `Rings`, `DlBar`, `EditView`, `ZoomView`): sin `new` dentro de `onDraw`, `Paint`/`Path`/`RectF` reutilizados.
- `TrimEditor.tick` (pendiente): reutiliza un solo `Runnable`.

### 5. Bola flotante
Mide el costo en reposo (CPU despertares/h con `dumpsys batterystats`) y durante el arrastre. Verifica que:
- La bola reacciona al instante a grabar/pausar/detener (por `poke()`), también desde el tile y la app.
- No hay fugas de ventana al quitar la bola o revocar el permiso de superposición.
- Arrastrar no hace `updateViewLayout` sin cambios.
No cambies su aspecto ni el orden Z.

### 6. Seguridad
- Aplica el plan de la sección C del informe que aún está ⚠️: (a) crear firma propia de release en `app/build.gradle` (indica cómo hacer el keystore sin guardarlo en el repo; avisa que cambiar de firma obliga a reinstalar), (b) probar R8 (`minifyEnabled true`) con reglas mínimas y validar grabar/capturar/recortar/actualizar, (c) declarar `foregroundServiceType` en `FloatService` si se sube `targetSdk` a 34.
- Revisa que ningún `Intent` exportado permita acciones sin consentimiento del usuario.
- Revisa `VideoProvider` contra recorrido de rutas (`../`).

### 7. Errores visuales y de funcionamiento
Recorre la app en es/en/pt y en pantallas angostas (320 dp) y grandes: textos cortados, solapes, modo oscuro/claro y los temas. Prueba: volver a la app tras 5 min en segundo plano desde cada pestaña (se suelta toda la página en `onTrimMemory`), con diálogos abiertos y durante una grabación. Lista y corrige lo que falle **sin cambiar el diseño**.

### 8. Cierre
- Actualiza `docs_ia/05_INFORME_AUDITORIA.md` (marca ✅ lo hecho, con cifras medidas) y `CAMBIOS.md`.
- Entrega: lista de cambios por archivo, lo que se midió, lo que no se pudo probar y los riesgos.

## Formato de tu respuesta
Español sencillo. Primero un resumen de 5 líneas; luego una tabla (problema → arreglo → archivo → verificado/no verificado); al final riesgos y cómo probarlos.
