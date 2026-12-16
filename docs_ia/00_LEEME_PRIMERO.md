# RecLite / GrabaPantalla — LEE ESTO PRIMERO (carpeta para IAs)

Esta carpeta explica cómo funciona la app para que una IA (o una persona) pueda trabajar en ella sin romper nada.
Léela en este orden:

| Archivo | Para qué sirve |
|---|---|
| `00_LEEME_PRIMERO.md` | Este resumen y las reglas de oro |
| `01_ARQUITECTURA.md` | Cómo se reparten el trabajo las piezas (servicios, pantallas, motores, hilos) |
| `02_MOTORES.md` | Cada motor por dentro: Pipe, Rescue, ShotEngine, Bench, Cfg, FloatService, L, Theme, Updater |
| `03_ARCHIVOS.md` | Qué hace cada uno de los 40 archivos .java, el manifest y los assets |
| `04_REGLAS_DEL_PROYECTO.md` | Lo que NO se puede cambiar y por qué |
| `05_INFORME_AUDITORIA.md` | Todos los problemas encontrados: cuáles ya se arreglaron y cuáles quedan |
| `06_PROMPT_PARA_IA.md` | Prompt largo para otra IA con el trabajo que queda (el que necesita un teléfono real) |
| `07_MEDIR_RAM.md` | Cómo medir la RAM de verdad (nada de esto se pudo medir al hacer el parche) |
| `08_SUGERENCIAS.md` | Ideas de funciones y mejoras técnicas (propuestas, sin implementar salvo las marcadas ✅) |

## Qué es la app
Grabadora de pantalla para Android (paquete `com.leo.grabapantalla`, versión 3.1, versionCode 40, minSdk 21, targetSdk 33,
compileSdk 34, AGP 8.2.2). Java puro, **sin AndroidX, sin librerías externas**: toda la interfaz está dibujada con Canvas/vistas
propias (no hay layouts XML). Graba video (+ audio interno y/o micrófono), hace capturas, tiene bola flotante, biblioteca,
recorte sin recodificar, visor/editor de capturas, tutorial, temas Material You, tres idiomas (es/en/pt) y actualizador
propio desde GitHub Releases.

## Reglas de oro (resumen; detalle en `04_REGLAS_DEL_PROYECTO.md`)
1. **No agregar funciones nuevas** salvo las que el dueño pida expresamente. Solo mejorar las que ya existen.
2. **No cambiar nada que se vea** (o que sea imperceptible al ojo). Mismos colores, tamaños, textos, animaciones.
3. **No tocar el intervalo de cuadros clave (1 s)**: el editor de recorte corta en cuadros clave.
4. Los textos están en español y ese español es la *llave* de traducción. Texto nuevo ⇒ fila nueva en `assets/lang.txt`.
5. Nada de librerías nuevas. Nada de red salvo GitHub (actualizador) y el correo de soporte (intent, no red).
6. Todo cambio de memoria/rendimiento se justifica con el código y se **mide en un teléfono** (ver `07_MEDIR_RAM.md`).
7. Al terminar, anotar en `CAMBIOS.md` (lo más nuevo arriba) y no subir `versionName/versionCode` a menos que se publique.

## Estado de la última auditoría
Se aplicaron mejoras de RAM, rendimiento, seguridad del actualizador (ver
`05_INFORME_AUDITORIA.md`). **No se pudo compilar ni probar en un teléfono** al hacerlas: compila, prueba y mide antes de publicar.
