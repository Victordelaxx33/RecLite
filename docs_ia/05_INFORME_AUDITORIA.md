# 05 — Informe de auditoría (RecLite 3.0, parche 2)

**Importante:** no había Android SDK ni teléfono al hacer esto. Se comprobó que el código parsea (javac, comparando errores contra el original:
los únicos errores son clases de Android que faltan en ese entorno) y se revisó a mano. **Nada se compiló ni se midió.** La meta 80 → 40 MB NO está verificada.

## A. Memoria (RAM)
| # | Problema encontrado | Estado |
|---|---|---|
| A1 | Caches de miniaturas acotadas por **cantidad** de elementos (el tamaño real dependía de la resolución). | ✅ Ahora por **bytes**: `Media.CACHE` 2,5 MB, `Shots.CACHE` 4 MB. |
| A2 | Al ocultar la app solo se soltaba la Biblioteca; las tarjetas seguían retenidas en `cardMap` (fuga de vistas). | ✅ `onTrimMemory ≥ UI_HIDDEN` suelta TODA la página (cualquiera), limpia `cardMap`/`mv`/referencias y la reconstruye en `onResume` con el mismo scroll. |
| A3 | `ShotViewer` decodificaba hasta 12 MP (~48 MB ARGB_8888) y `ShotEditor` 8 MP. | ✅ Tope ~6 MP en ambos (una pantalla de 1440×3200 son 4,6 MP: sin pérdida visible; en pantallas 4K se reduce). |
| A4 | `EditView`: la pila de deshacer guardaba el bitmap COMPLETO de cada recorte, sin límite. | ✅ Máx. 3 recortes deshacibles (lo más viejo se recicla). |
| A5 | RAM real dominada por buffers gráficos de ventanas y framework (~80 MB en primer plano). | ⚠️ No se puede bajar solo con Java: medir con `07_MEDIR_RAM.md`. |
| A6 | Ventana 1×1 permanente del menú de la bola. | ⚠️ Se deja (cambiarla altera el orden Z). Documentado. |
| A7 | Fuentes Nunito: 4 × ~132 KB. | ⚠️ Menor; sin cambio. |

## B. Rendimiento, FPS e input lag
| # | Problema | Estado |
|---|---|---|
| B1 | `RecButton` redibujaba ~30 veces/s incluso **en pausa**. | ✅ En pausa el anillo se detiene y se reanuda al salir de pausa. |
| B2 | La bola sondeaba cada 2–3 s aunque no pasara nada. | ✅ Ahora es por eventos: `RecorderService.fire()` → `FloatService.poke()`. El reloj solo es red de seguridad (5 s; 15 s con pantalla apagada; 0,5–1 s en estados activos). |
| B3 | `Pipe.put` creaba un `ByteBuffer` nuevo por cada muestra (30–120/s). | ✅ Se reutiliza un envoltorio (`wrapBuf`). Menos basura → menos pausas de GC mientras juegas. |
| B4 | `VideoPlayer.tick` creaba un `Runnable` cada 200 ms y cambiaba el texto del tiempo 5 veces/s. | ✅ Un solo `Runnable`; el texto solo cambia al cambiar el segundo. |
| B5 | Rescue.Journal duplica las escrituras a disco al grabar (puede causar tirones en discos lentos). | ⚠️ Se mantiene (es la red de seguridad); ya existe el ajuste "Copia de rescate". Probar con y sin ella en un equipo gama baja. |
| B6 | Contrapresión de `Pipe`: si el escritor se atrasa, el hilo de video puede esperar hasta ~2 s. | ⚠️ Sin cambio; sensible a discos lentos. Medir en dispositivo. |
| B7 | Mejoras de rendimiento de parches anteriores (candado del audio, pool de búferes, sin cuadros B, orden de biblioteca, `Cfg.dir()` en cache, etc.). | ✅ Ya estaban; se verificó que siguen intactas. |
| B8 | `TrimEditor.tick` también crea un `Runnable` por tick. | ⚠️ Pendiente (menor). |

## C. Seguridad y vulnerabilidades
| # | Problema | Estado |
|---|---|---|
| C1 | `Downloader` aceptaba cualquier URL, http y redirecciones a cualquier sitio. | ✅ Solo https y solo github.com / *.github.com / *.githubusercontent.com, revisado en cada redirección. |
| C2 | El APK bajado no se comparaba con la firma de la app instalada (Android lo rechazaba al final, tras la descarga). | ✅ `sameSigner`: si la firma es claramente distinta se borra y se avisa; si no se puede verificar, no bloquea. |
| C3 | `Updater.get` sin tope de tamaño y aceptaba http. | ✅ Solo https y máx. 4 MB. |
| C4 | Tráfico en claro no declarado en el manifest. | ✅ `usesCleartextTraffic="false"`. |
| C5 | Release firmado con la **clave debug** (`signingConfigs.debug`). | ⚠️ Sin cambio (requiere tu keystore). Cualquiera con la clave debug pública puede firmar una "actualización". Crea tu keystore y úsalo — ojo: cambiar la firma obliga a desinstalar la versión instalada. |
| C6 | `minifyEnabled false`: sin R8 (APK más grande y fácil de leer). | ⚠️ Activarlo reduce tamaño y algo de RAM de clases, pero hay que probarlo con reglas (clases del manifest, servicios, vistas propias). |
| C7 | `MainActivity` exportada acepta el extra `gp.rec` de cualquier app. | ⚠️ Riesgo bajo: el sistema igual pide permiso de captura. Documentado. |
| C8 | `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`. | ⚠️ Riesgo de política en Google Play; no afecta si se distribuye por GitHub. |
| C9 | `FloatService` es servicio en primer plano sin `foregroundServiceType`. | ⚠️ Funciona con targetSdk 33; con targetSdk ≥ 34 se bloquea. Hay que declarar un tipo (p. ej. `specialUse`) antes de subir el target. |

## D. Avisos rojos "solo gama alta"
Se probaron y **se quitaron a pedido del dueño**. No hay texto rojo en la app.

## G. Parche 3: CPU/GPU mientras se juega y se graba
Hallazgo importante: casi todo el costo de grabar un juego es del sistema (la pantalla virtual que copia cada cuadro y el codificador de video por hardware), y eso depende de **resolución × fps × bitrate** del perfil, no del código de la app. El código de RecLite ya estaba ligero (cola con pool de búferes, sin basura por cuadro, notificación cada 15 s, bitrate que baja solo si el codificador se atrasa o el teléfono se calienta). Lo que sí se recortó:
| # | Cambio | Estado |
|---|---|---|
| G1 | Audio: bloques de 2048 cuadros (la mitad de despertares del hilo de audio). | ✅ |
| G2 | Hilo de video: prioridad de primer plano (antes la de "display"). | ✅ |
| G3 | Bola escondida: sin actualizar el reloj/ventana cada segundo; reloj interno a 3 s. | ✅ |
| G4 | `RecorderService.tick` ya no llama a la bola cada segundo (`fireTick`). | ✅ |
| G5 | Si el juego sigue con lag: bajar el perfil (Medio o Bajo en "Perfiles recomendados"), 30 fps o 720p. Es lo que más pesa. | ℹ️ ajuste del usuario |
| G6 | Idea pendiente (necesita pruebas): al pausar, quitar la superficie de la pantalla virtual para que no se copie ningún cuadro; en algunos teléfonos da problemas al reanudar. | ⚠️ no aplicado |
| G7 | Pendiente de medir: costo de la "Copia de rescate" (doble escritura) en gama baja. | ⚠️ |

## H. Parche 4: bola flotante y input lag
Causa más probable de que haya más input lag con la bola activa: **capas**. Con la bola hay 2 ventanas overlay sobre el juego (bola + menú de 1×1 siempre presente). Cada capa extra que el sistema no puede mandar directo a pantalla obliga a componer con la GPU, y eso suma carga y un cuadro de retraso.
| # | Cambio | Estado |
|---|---|---|
| H1 | Ventana del menú con `alpha 0` mientras está cerrado (no se compone) y `alpha 1` al abrir. | ✅ |
| H2 | `updateViewLayout` solo cuando algo cambió de verdad (caché `sR`/`sM`). | ✅ |
| H3 | Pendiente de medir: `adb shell dumpsys SurfaceFlinger` con la bola activa/desactivada (cuenta de capas y si hay "client composition"); jugar y comparar. | ⚠️ |
| H4 | Idea: mientras graba con la bola escondida, reducir aún más la ventana-tira (14×72 dp). Aporta poco; no aplicado. | ⚠️ |
| H5 | Si el lag persiste con la bola: desactivarla al jugar y usar el tile de ajustes rápidos para grabar (cero ventanas). | ℹ️ |

## E. Errores visuales / de funcionamiento
Con el código solo se pudo revisar la lógica de dibujo; no se vio la app en pantalla. Pendiente de revisar en un teléfono: cortes de texto en
inglés/portugués (los textos traducidos pueden ser más largos) y el reconstruido de la página tras volver a la app.

## F. Riesgos de los cambios de este parche (probar primero)
1. Soltar toda la página al ocultar la app: probar volver a la app desde cada pestaña (Grabar, Biblioteca, Ajustes) con diálogos abiertos y durante una grabación.
2. `FloatService.poke()`: probar grabar/pausar/detener desde la bola, el tile y la app; la bola debe reaccionar al instante.
3. `sameSigner`: probar una actualización real firmada con la misma clave.
4. `Pipe.put` con `wrapBuf`: grabar 10 min con audio y confirmar que el MP4 sale con audio y video sincronizados.
5. Visor de capturas en pantallas 4K (se decodifica a menor resolución).
