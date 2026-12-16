# 07 — Cómo medir la RAM de verdad

La meta (80 MB → 40 MB) **no está verificada**: el parche se hizo sin teléfono. Para saber el resultado real:

```
adb shell dumpsys meminfo com.leo.grabapantalla
```
Fíjate en **TOTAL PSS** y en las filas *Java Heap*, *Native Heap*, *Graphics*, *Code*.

## Escenarios (mide cada uno antes y después, mismo teléfono)
1. App recién abierta en la pestaña Grabar.
2. Biblioteca con muchos videos y capturas (haz scroll arriba y abajo).
3. App en segundo plano 30 s (HOME) → debe bajar mucho por la suelta de pantalla (`onTrimMemory`).
4. Con la bola activa y la app cerrada.
5. Grabando 1 minuto (1080p 60 fps y gama de tu teléfono).
6. Visor/editor de una captura grande.

Para forzar el recorte de memoria: `adb shell am send-trim-memory com.leo.grabapantalla UI_HIDDEN` (o MODERATE).

## Qué esperar
- *Java Heap* y las miniaturas: ya acotados (2,5 MB + 4 MB), la mejora se nota en Biblioteca y en segundo plano.
- *Graphics* (buffers de ventana/GPU) y *Code* (framework) dominan en primer plano y **no se bajan desde Java**: dependen de la resolución de pantalla y del sistema.
- Si tras medir sigue lejos de 40 MB, mira primero Graphics y las ventanas de `FloatService`.

## Reglas
- Reporta las cifras tal cual salgan; no las estimes.
- Compara siempre con el mismo escenario y el mismo teléfono.
