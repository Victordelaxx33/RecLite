# 08 — Sugerencias para mejorar RecLite

Ideas ordenadas por valor/esfuerzo. Son **propuestas**: ninguna está implementada (salvo las marcadas ✅). Antes de hacer una, el dueño debe aprobarla (regla: no agregar funciones sin que las pida).

## Funciones para el usuario
| # | Idea | Valor | Esfuerzo | Nota |
|---|---|---|---|---|
| 1 | ✅ Etiqueta «Guardado en la galería» en cada video de la biblioteca | Alto | Bajo | Hecha en el parche 5. Se compara por nombre de archivo en Movies/GrabaPantalla. |
| 2 | Compartir directo a WhatsApp/TikTok comprimiendo (volver a codificar a menor bitrate) | Alto | Medio | Muchos videos de juego pesan demasiado para enviarlos. |
| 3 | Limpieza automática: borrar los más viejos cuando queden menos de X GB, o avisar | Alto | Bajo | Hoy el espacio libre solo se vigila al grabar. |
| 4 | «Modo juego» de un toque: perfil ligero + bola oculta + sin copia de rescate | Alto | Bajo | Junta ajustes que ya existen en un interruptor. |
| 5 | Mover a la galería (en vez de copiar) para no duplicar almacenamiento | Medio | Bajo | Hoy «Copiar a la galería» duplica el archivo. |
| 6 | Reducir ruido del micrófono (NoiseSuppressor / AutomaticGainControl) | Medio | Bajo | Mejor voz al comentar un juego. |
| 7 | Búsqueda y orden en la biblioteca (nombre, tamaño, duración) | Medio | Medio | Cuando hay muchos videos. |
| 8 | Favoritos / proteger de borrado y de la limpieza automática | Medio | Bajo | |
| 9 | Grabar automáticamente al abrir un juego elegido | Alto | Medio | Requiere detectar la app en primer plano (permiso de uso/accesibilidad): pensar bien la privacidad. |
| 10 | Quitar audio / extraer solo audio / convertir a GIF desde el recorte | Medio | Medio | |
| 11 | Mostrar tiempo y espacio restante estimado mientras se graba | Medio | Bajo | Ya se conoce el bitrate y el espacio libre. |
| 12 | Cámara frontal en una burbuja | Medio | Alto | Pesa en gama baja; marcar «solo gama alta». |

## Técnicas
| # | Idea | Valor | Esfuerzo |
|---|---|---|---|
| T1 | **Firma de release propia** (hoy usa la clave debug) y checksum SHA-256 publicado junto al APK para el actualizador | Muy alto | Bajo |
| T2 | R8 (`minifyEnabled true`) con reglas mínimas: APK más chico y menos clases cargadas | Alto | Medio (probar todo) |
| T3 | `foregroundServiceType` en `FloatService` y revisar el cambio a targetSdk 34/35 | Alto | Medio |
| T4 | Revisar el callback de `MediaProjection` (Android 14: `registerCallback` antes de crear la pantalla virtual; compartir solo una app) | Alto | Bajo |
| T5 | Medir con Perfetto/`dumpsys gfxinfo`/`dumpsys SurfaceFlinger` (capas, cuadros perdidos) y guardar las cifras en `docs_ia/` | Alto | Bajo |
| T6 | CI (GitHub Actions) que compile y revise `lang.txt` (3 columnas) en cada cambio | Alto | Bajo |
| T7 | Probar pausar quitando la superficie de la pantalla virtual (ahorra GPU en pausa) en varios teléfonos | Medio | Medio |
| T8 | Registrar cuadros perdidos y retraso del codificador en `Diag` y mostrarlo en el informe de soporte | Medio | Bajo |
| T9 | Tests unitarios de `L` (traducción por fragmentos), `Cfg.size/bitrate` y `Media.time/bytes` | Medio | Bajo |
| T10 | Medir el costo de «Copia de rescate» (doble escritura) y decidir si por defecto va apagada en gama baja | Medio | Bajo |

## Orden recomendado
T1 → T4 → T5 → 4 → 3 → 2 → T2/T3.
