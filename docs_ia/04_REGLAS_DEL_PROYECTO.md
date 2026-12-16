# 04 — Reglas del proyecto (obligatorias)

## Lo que se pidió y sigue vigente
1. **Sin funciones nuevas** salvo las que el dueño pida expresamente (hasta ahora: «Guardado en la galería» en la biblioteca y el aviso rojo «Recomendado para gama alta» en la bola). Si una función está incompleta o mal, se mejora.
2. **Sin cambios visuales** (o imperceptibles al ojo humano). No tocar colores, tamaños, márgenes, textos ni animaciones.
3. **No romper el funcionamiento.** Optimizar sin cambiar el comportamiento.
4. Objetivo de memoria: bajar el uso de RAM (≈80 MB → ≈40 MB) sin que se note. **Hay que medirlo en un teléfono**; el parche anterior no lo pudo medir.

## Lo que NO se debe tocar (y por qué)
- **Intervalo de cuadro clave de 1 s** en `Pipe` (no gama baja): el recorte sin recodificar corta en cuadros clave; con 2 s el recorte pierde precisión.
- **Ventana 1×1 de menú de `FloatService`**: crearla perezosamente cambia el orden Z y puede tapar la bola o el menú.
- **`Trim` sin recodificar**: no cambiarlo a recodificar (más lento y pierde calidad).
- **Español como llave de traducción**: cambiar un texto en español sin cambiar su fila de `lang.txt` rompe la traducción de ese texto.
- **Servicios `mediaProjection`**: Android exige `foregroundServiceType` y el permiso `FOREGROUND_SERVICE_MEDIA_PROJECTION` (ya están en el manifest).
- **No exportar** `VideoProvider`, `ShotViewer`, `ShotEditor`, servicios.

## Cómo trabajar bien
- Edita con cambios pequeños y revisa con `diff` contra la versión anterior.
- Texto visible nuevo ⇒ 3 columnas separadas por TAB en `lang.txt`. Verifica con: `awk -F'\t' 'NF!=3' assets/lang.txt`.
- Sin AndroidX ni librerías. Java 8 (`sourceCompatibility 1.8`). minSdk 21: protege con `Build.VERSION.SDK_INT` lo que sea de API más nueva.
- Nada de trabajo pesado en el hilo principal ni por cuadro. Reutiliza objetos (`Paint`, `Rect`, `ByteBuffer`, `Runnable`).
- Cada `Bitmap` grande se recicla/suelta cuando ya no se usa; las caches se acotan por **bytes**, no por cantidad.
- Cualquier cosa de red: solo https y solo GitHub.
- Anota todo en `CAMBIOS.md` (arriba) en español simple y di qué **no** se pudo probar.
- Si no puedes compilar o medir, dilo claro; no inventes cifras.
