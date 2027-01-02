# Panel de anuncios: estado en la app y etiqueta

- Aviso "Ya esta activo / Llegando / Falta publicar" que compara con el archivo que lee la app, y marca por anuncio.
- Pestaña "Etiqueta" en Diseño: texto, palabras rapidas, estilo y color.
- Tocar una parte de la vista previa abre su ajuste.
- Duracion rapida en Envio y "Termina en N dias" en la lista.

---

# Panel de anuncios: borrar, publicar y firma sin pildora

- "Borrar" pide confirmacion y quita el anuncio tambien de GitHub. Nuevo boton "Borrar todos".
- "Publicar" muestra que va a cambiar y al final confirma si GitHub lo recibio, o por que no.
- Reintenta si GitHub cambio mientras tanto e ignora la copia vieja que a veces devuelve tras publicar.
- Firma "Solo texto": ya no dibuja borde de pildora y se oculta la opcion de color.

---

# Panel de anuncios: no veia lo nuevo de GitHub

Con cambios sin publicar, el panel no leia GitHub y al publicar borraba lo nuevo. Ahora junta las dos listas
(al abrir y al publicar) y vuelve a leer GitHub al regresar a la pagina.

---

# Panel de anuncios: cambios que no se guardaban

- Al volver a abrir un anuncio, "Centro" o "Normal" pasaban a ser la primera opcion (Izquierda, Pequeña, Poco).
- Salir con la flecha o con "atras" del telefono perdia los cambios: ahora se guardan (falta publicar).
- Al cambiar un texto en español se quita la traduccion de plantilla que quedaba en ingles y portugues.
- Las traducciones de la lista y las opciones ya no se corren si queda una linea vacia.
- La pestaña de diseño elegida y los contadores ya no salen cortados.

---

# RecLite 3.2 (tamaños y errores del panel)

Pedido del dueño. No se compiló el APK ni se probó en un teléfono. El panel se probó en un navegador.

- Imagen y GIF: pequeño 165, normal 195, grande 250 de alto como máximo, y 66 %, 84 % y 100 % del ancho. También aplica a la portada de TikTok y YouTube.
- Letras: título 23, 26 y 30; mensaje 14, 15 y 17.
- Panel: la vista previa se mueve hasta lo que se está cambiando; el GIF no vuelve a empezar al escribir; "oscurecer lo de atrás" se ve mientras se edita; escala sin `zoom`; el aviso ya no tapa el título.

---

# RecLite 3.2 (anuncios nuevos, fondos y panel)

Pedido del dueño. No se compiló el APK ni se probó en un teléfono. El panel se probó en un navegador.

- Vuelven los colores y letras del primer rediseño; firma en píldora.
- Fondos mejorados: burbujas, aura, ondas, puntos, rayas y destellos (nuevo).
- Nuevas opciones: intensidad del fondo (`fondo`), tamaño del mensaje, estilo y posición de la firma.
- Tutorial: megáfono de novedades en el primer paso, con el mismo color que los demás.

---

# RecLite 3.2 (ajustes de firma y tutorial)

Pedido del dueño. No se compiló el APK ni se probó en un teléfono.

- Firma sin ícono: píldora pequeña solo con el nombre.
- Primer paso del tutorial: logo dentro de un cuadrito redondeado, con la onda detrás.
- Publicados anuncios de prueba (solo se ven desde la versión 3.2).

---

# RecLite 3.2 (firma, fondos e ícono del tutorial)

Pedido del dueño. No se compiló el APK ni se probó en un teléfono.

- Primer paso del tutorial con el ícono original de la app.
- Fondos con dibujo más minimalistas: círculos, aros, puntos y píldoras.
- Firma nueva: píldora pequeña con el ícono de la app y el nombre.

---

# RecLite 3.2 (onda en el tutorial)

Pedido del dueño. No se compiló el APK ni se probó en un teléfono.

- Los íconos del tutorial usan la misma onda expansiva del botón de grabar (`Wave.java`).

---

# RecLite 3.2 (anuncios como antes, fondos y firma)

Pedido del dueño. No se compiló el APK ni se probó en un teléfono.

- Los anuncios vuelven al diseño original de la 3.2.
- Mejorados solo los fondos con dibujo (burbujas, ondas, puntos y rayas).
- Firma centrada, en letra inclinada y sin guion.
- Título y mensaje un poco mejor espaciados.
- Imagen, GIF y video sin cuadro gris, con esquinas redondeadas.

---

# RecLite 3.2 (renovación de los anuncios)

Pedido del dueño. El código de los anuncios se comprobó con `javac` contra declaraciones mínimas de Android (no con el SDK real). No se compiló el APK ni se probó en un teléfono. El panel web se probó en un navegador (móvil y PC).

- Versión 3.2 (versionCode 41).
- Panel: la cuenta atrás terminada ahora muestra «¡Ya llegó el momento!», igual que la app.
- Ventana de anuncio nueva: cabecera con dibujo (burbujas, ondas, puntos, rayas o liso), ícono con halo, botón X, título más grande, lista en tarjeta, cuenta atrás en cajas, cupón para el código y encuesta con casillas.
- Botones nuevos con ícono, texto y flecha (degradado, color plano, suave o con borde). Compartir y Omitir en una fila.
- Colores propios por tipo: novedad violeta, importante ámbar, encuesta turquesa, cierre coral.
- Buzón nuevo con filtros (Todos, Sin leer, Novedades, Importante, Encuesta) y los no leídos resaltados.
- 7 íconos nuevos. Campos nuevos: `diseno`, `icono_forma`, `puntos_estilo`, `nota`, `firma`.
- Sin animaciones continuas en los anuncios (se quitaron las ondas animadas alrededor del ícono).
- Panel `anuncios.html`: interfaz nueva, vista previa igual a la app, diseños listos, «Sorpréndeme» y color del panel.

---

# RecLite 3.1 (idioma en la web)

- Botón de idioma (ES / EN / PT) en la web.

---

# RecLite 3.1 (vuelta a PolyForm)

Pedido del dueño. No se compiló ni se probó en un teléfono.

- Licencia: se vuelve de GPL-3.0 a PolyForm Strict 1.0.0 con permisos extra. Sin botón «Pedir permiso»: se pide por privado en TikTok.
- Nuevas preguntas en la pantalla de licencia.

---

# RecLite 3.1 (permisos extra)

Pedido del dueño. No se compiló ni se probó en un teléfono.

- Se permite compartir el APK oficial sin modificar y promocionar la app.
- «Pedir permiso» abre TikTok. Pantalla de licencia con 8 permisos y 8 restricciones.

---

# RecLite 3.1 (cambio de licencia)

Pedido del dueño. No se compiló ni se probó en un teléfono.

- Licencia: de CC BY-NC-ND 4.0 a PolyForm Strict 1.0.0. Nuevo `PERMISOS.md` y plantilla para pedir permiso.
- Actualizados: pantalla de licencia en la app (con botón «Pedir permiso»), README, web y cabeceras del código.

---

# RecLite 3.1 (parche rendimiento y grabaciones anteriores)

Pedido del dueño. La app no se compiló ni se probó en un teléfono.

- Grabación: el relleno de cuadros repetidos espera 1,35/fps (antes 1/fps), para no meter un repetido pegado a un cuadro real que llega un poco tarde. En pantalla quieta habrá menos fps que los pedidos.
- Grabación: el hilo de video despierta menos veces en vacío (espera de 50 ms en vez de 10 ms).
- Las miniaturas de capturas ya no se decodifican mientras se graba.
- Biblioteca: botones «Buscar mis grabaciones / capturas» (`Folder.java`, selector de carpetas del sistema, sin permiso de galería).
- Al desinstalar, Android 10+ ofrece conservar los datos de la app (`hasFragileUserData`).

---

# RecLite 3.1 (parche imágenes guardadas)

Pedido del dueño. La app no se compiló ni se probó en un teléfono.

- Imágenes, GIF y stickers de anuncios se guardan en el teléfono (`ImgCache.java`) y se descargan una sola vez.
- Se borran cuando ningún anuncio publicado los usa (tras leer la lista nueva con internet).

---

# RecLite 3.1 (parche efectos)

Pedido del dueño. La app no se compiló ni se probó en un teléfono.

- Corregido: el confeti (y las animaciones de entrada) no salían en teléfonos modestos.
- El efecto se dibuja en `EffectLayout.java` (reemplaza a `Confetti.java`). Efectos: confeti, nieve, corazones, estrellas.
- Las imágenes que no son WebP ya no se decodifican dos veces en Android 9+.

---

# RecLite 3.1 (parche rediseño de anuncios)

Pedido del dueño. La app no se compiló ni se probó en un teléfono.

- Panel rediseñado: inicio con revisión de errores, vista previa interactiva, deshacer/rehacer, soltar o pegar imágenes.
- Antes de publicar se comprueba que las imágenes existan.
- Corregido: tocar el icono del menú no cambiaba de pestaña.
- App: cuenta atrás en vivo, tocar una imagen para verla en grande, botón Compartir.

---

# RecLite 3.1 (parche GIF)

Pedido del dueño. No se compiló ni se probó en un teléfono.

- Los anuncios muestran GIF animados (`GifView.java`, máximo 6 MB). El panel los sube sin convertirlos y acepta enlaces de Giphy.

---

# RecLite 3.1 (parche imágenes de anuncios)

Pedido del dueño. No se compiló ni se probó en un teléfono.

- Si una imagen no carga, sale un cuadro de error que se puede tocar para reintentar.
- Los enlaces de página de GitHub o Drive se convierten en enlace directo.
- Carpeta `capturas_anuncios/`; el panel sube imágenes (reducidas a 1280 px) o deja elegirlas de la carpeta.

---

# RecLite 3.1 (parche anuncios 3)

Pedido del dueño. No se compiló ni se probó en un teléfono.

- Personalización: segundo color, cabecera, alineación, tamaño del título, esquinas, estilo de botones, emoji, animación de entrada, confeti, ocultar fecha.
- Funciones: hasta 4 botones con icono y texto según el enlace, código para copiar, cuenta atrás, espera antes de omitir.
- Enlaces: se completan solos (app y panel).
- Panel: estilos rápidos, plantillas nuevas, historial para recuperar versiones, probar botones desde la vista previa.

---

# RecLite 3.1 (parche anuncios 2)

Pedido del dueño. No se compiló ni se probó en un teléfono.

- Iconos de anuncios nuevos en dos tonos (`AnuncioIcon.java`), 15 en total; el panel usa la misma geometría.
- Anuncios con video: miniatura de YouTube con botón de reproducir.
- Buzón: vista previa del mensaje, fecha y «Marcar todo como leído».
- Panel `anuncios.html` rehecho (ver ANUNCIOS.md).

---

# RecLite 3.1 (parche tarjeta de Grabar)

Pedido del dueño. No se compiló ni se probó en un teléfono.

- Tiempo más grande, resumen y ayuda en píldoras, borde fino del color del tema y más aire alrededor del botón.

---

# RecLite 3.1 (parche biblioteca y reproductor)

Pedido del dueño. No se compiló ni se probó en un teléfono.

- Biblioteca (videos): cabecera más compacta, miniatura más ancha con la duración encima, acciones con nombre. Se quita el botón de reproducir: se reproduce tocando la tarjeta o la miniatura.
- Reproductor: barra inferior en un panel redondeado. El botón de pausa queda como antes.

---

# RecLite 3.1 (parche Ajustes) — pantalla más ordenada

Pedido del dueño. No se compiló ni se probó en un teléfono.

- Resumen de arriba: resolución en grande y el resto en píldoras.
- «Tu equipo»: cada dato en su fila.
- Video, Audio, Grabación y Apariencia: una tarjeta por sección, con separadores e iconos.
- Tutorial, Soporte y Licencia en una sola tarjeta. Iconos en los títulos de sección.
- Sin imágenes, librerías ni animaciones nuevas. No se midió la RAM.

---

# RecLite 3.1 (parche logo interno) — logo más minimalista

No se compiló ni se probó en un teléfono.

- `IconView.drawLogo`: sin fondo; contorno de teléfono más grueso y redondeado, muesca y punto rojo con halo. Usa el color del tema (más oscuro sobre las placas claras de Novedades y actualización). El icono del lanzador no cambia.

---

# RecLite 3.1 (parche visor) — transición más bonita al abrir una captura

No se compiló ni se probó en un teléfono.

- **Entrada:** la ventana sigue creciendo desde la miniatura (la anima el sistema, sin costo para la app). Ahora la imagen entra desde 88 % de su tamaño con un rebote suave (`OvershootInterpolator`, 420 ms) en vez del acercamiento corto de antes.
- **Sin lag:** solo alpha + escala, y con `withLayer()` la vista se anima como una textura de la GPU, sin redibujarse por cuadro. No se decodifica nada extra ni se usa más memoria.
- **Salida:** `shot_out.xml` ahora encoge hasta 90 % (antes 94 %) mientras se desvanece, algo más marcada.
- **Falta probar:** que el rebote se sienta bien en tu teléfono, y en gama baja que no se note corte al abrir capturas muy grandes.

---

# RecLite 3.1 (parche bola → grabar sin abrir la app)

No se compiló ni se probó en un teléfono.

- **Causa:** `BallActivity.ready()` exigía que ya se hubiera mostrado el aviso de batería (`batt_asked`). Si RecLite ya estaba «sin restricción» en el teléfono, ese aviso nunca se pedía, `batt_asked` quedaba en falso y la bola siempre mandaba a RecLite al tocar grabar.
- **Arreglo:** ahora también vale que Android ya tenga a RecLite sin restricción de batería. Con eso, grabar desde la bola solo muestra el aviso del sistema y empieza.
- **Si aún abre la app:** es que falta de verdad un permiso (superposición, micrófono, notificaciones o almacenamiento); la app los pide como siempre.

---

# RecLite 3.1 (parche soporte, TikTok y bola) — copiar informe, iconos nuevos y bola sin retraso

Pedido del dueño. No se compiló ni se probó en un teléfono (solo se revisó la sintaxis y se dibujaron los iconos aparte).

- **Soporte → «Copiar informe»:** botón nuevo en la tarjeta «Se adjunta solo». Arma en un hilo de fondo todo el informe técnico (el mismo texto que se manda por correo, sin lo que escribes en el formulario) y lo deja en el portapapeles con el aviso «Informe copiado». Textos nuevos en `lang.txt`.
- **Icono de arriba:** el «?» de la esquina ahora es el logo de TikTok, rediseñado (`IconView.TIKTOK`: nota gruesa con efecto de doble imagen). Al tocarlo sale el mismo minimenú con el nombre del creador. El «?» sigue en Ajustes → Ayuda.
- **Botón del minimenú:** ya no es TikTok sino un icono nuevo «abrir enlace» (`IconView.OPEN`, en el color principal). También se añadió `IconView.COPY`.
- **Bola flotante (retraso al arrastrar):** (1) antes cada evento del dedo mandaba una orden al sistema (`updateViewLayout`); ahora se junta y se manda **una sola por cuadro** con `Choreographer` (`schedUpd/flushUpd`). (2) Mientras el dedo está sobre la bola, el hilo de la pantalla sube a prioridad `DISPLAY` y vuelve a la normal al soltar (`boostUi`), para que el codificador de video no lo deje esperando. (3) Con el dedo encima no se redibuja el reloj de la bola. No cambia nada que se vea.
- **Falta probar:** que compile, el arrastre de la bola grabando en un teléfono de gama baja, el botón copiar con el informe completo, y cómo se ven los iconos con cada tema.

---

# RecLite 3.1 (parche audio) — micrófono mudo / «interno + micrófono» solo con interno

Caso: informe de soporte de un Samsung A34 (Android 14, RecLite 3.0): con «Micrófono» no se oía nada y con «interno + micrófono» solo el interno. No se compiló ni se probó en un teléfono.

- **Causa (`RecorderService.startFg`, `AndroidManifest.xml`):** el servicio en primer plano solo declaraba el tipo `mediaProjection`. Desde Android 11 el sistema silencia el micrófono de un servicio que no declara el tipo `microphone`: el `AudioRecord` se crea y «funciona», pero entrega ceros. Los registros del informe lo confirman: la grabación termina bien y hay audio, pero sin señal del micrófono. En Android 14 además hace falta el permiso `FOREGROUND_SERVICE_MICROPHONE`.
- **Arreglo:** el manifiesto agrega el permiso y el tipo `mediaProjection|microphone` a `RecorderService`; `startFg` pide los dos tipos solo cuando se graba con micrófono (modos 1 y 3) y ya está concedido RECORD_AUDIO. Si el sistema lo rechaza (p. ej. arranque desde segundo plano) cae al comportamiento anterior y lo anota en el diagnóstico.
- **No cambia:** grabar sin micrófono (solo interno o sin audio) sigue exactamente igual: no se pide el tipo `microphone`.
- **Falta probar (importante):** en un Android 11-14 real, grabar con «Micrófono» y con «interno + micrófono» y escuchar el resultado, iniciando desde la bola y desde la app. Si el micrófono aún sale mudo, mirar el diagnóstico (línea «startForeground con micrófono falló»).

---

# RecLite 3.1 (parche fps) — grababa a ~50 fps pidiendo 60

No se compiló ni se probó en un teléfono. Es la causa más probable según el código, no una medición: hay que comprobarla grabando.

- **Qué se veía:** al guardar, el aviso «N fps reales» (cuadros guardados / segundos, `Pipe.realFps`) decía 49-51 con 60 fps pedidos. La biblioteca calcula sus fps con el mismo criterio (cuadros / duración), por eso coincide.
- **Causa (`Pipe`, configuración del codificador):** se le pedía `max-fps-to-encoder` = fps pedidos. Con fps = Hz de la pantalla (60 en 60 Hz) los cuadros llegan cada ~16,6 ms con una pequeña variación; el tope exacto descarta cualquier cuadro que llegue un poco antes de tiempo y la grabación queda en ~50 fps. No es el bitrate ni la adaptación automática: esa solo cambia el bitrate, nunca los fps.
- **Arreglo:** el tope solo se pone cuando la pantalla va a un múltiplo entero de los fps (30 en 60 Hz, 60 en 120 Hz), donde sí ahorra trabajo, y con 12 % de margen para que la variación no descarte cuadros. Con fps = Hz (60 en 60 Hz) y en cualquier otra relación no se pone tope. `repeat-previous-frame-after`, `operating-rate` y el resto no cambian.
- **Efecto secundario:** en relaciones no enteras (p. ej. 24 en una pantalla de 60 Hz) el codificador recibe todos los cuadros de la pantalla en vez de un tope que dejaba ~20 fps; el video queda más fluido que lo pedido y algo más pesado.
- **Límite que no se arregla desde aquí:** si el juego mismo corre a menos de 60 fps (o la pantalla baja de Hz), eso queda grabado: la grabación nunca inventa cuadros distintos.
- **Falta probar:** grabar un juego a 60 fps en un teléfono de 60 Hz y de 90/120 Hz y mirar el «fps reales» al guardar; probar 30 fps en 60 Hz.

---

# RecLite 3.1 (parche nitidez) — miniaturas menos pixeladas (capturas y videos)

No se compiló ni se probó en un teléfono.

- **Cuentas:** una tarjeta de captura mide ~165 dp de ancho (≈ 430-500 px en la mayoría de teléfonos), así que 512 px de ancho llena la pantalla sin pasarse; más de eso solo gasta RAM. La miniatura del video se ve en 80×112 dp (≈ 220×310 px), y 400 px en el lado largo la cubre con margen.
- **Capturas (`Shots.thumb`):** miniatura de 512 px de ancho exactos (antes ~260). Antes la reducción era por potencias de 2, así que el tamaño real variaba mucho; ahora se decodifica con la mayor reducción que aún deja el lado corto >= 512, se recorta primero (solo lo que se ve) y se ajusta a 512×666. Cada una pesa ~0,65 MB en RGB_565.
- **Videos (`Media`):** miniatura de 400 px en el lado largo (antes 220) y se guarda en RGB_565 (la mitad de memoria que el ARGB que devuelve el sistema; a este tamaño no se nota).
- **Memoria:** el tope de las cachés sube un poco, de 4 a 5 MB (capturas) y de 2,5 a 3 MB (videos), para que quepan varias miniaturas nítidas; ambas se vacían al pedirlo el sistema (`onTrimMemory`) y al editar/borrar. Se decodifica en el mismo hilo de fondo de siempre y la RAM transitoria al decodificar baja porque se recorta antes de escalar. No se midió: ver `docs_ia/07_MEDIR_RAM.md`.
- **Falta probar:** nitidez en tu teléfono, fluidez al desplazar una lista larga de capturas (se vuelven a decodificar las que salen de la caché) y la RAM de la pestaña.

---

# RecLite 3.1 (parche miniaturas de video) — se acabaron las miniaturas negras

No se compiló ni se probó en un teléfono.

- **Causa probable (`Media.load`):** la miniatura se sacaba siempre del segundo 0,3, y una grabación de pantalla suele empezar con cuadros negros/vacíos (y con cuadros clave cada 1 s, ese instante cae justo en el primer cuadro). Si el sistema devolvía un cuadro negro, se mostraba tal cual y quedaba en la caché.
- **Arreglo:** ahora se prueban hasta 4 momentos del video (mitad, cuarto, tres cuartos y 1 s; en videos muy cortos, mitad e inicio). Cada cuadro se mide con una rejilla de 12×12 puntos (144 lecturas, instantáneo) y se queda con el primero que no sea oscuro; en cuanto hay uno bueno no se decodifican más. Si todos son oscuros (un juego muy oscuro), usa el menos oscuro.
- **Calidad «más o menos»:** la miniatura sube de 160 a 220 px en el lado largo (~110 KB c/u) para que no se vea borrosa. La caché sigue limitada a 2,5 MB, así que el techo de RAM no cambia.
- **Mismo costo de siempre en lo demás:** sigue en un solo hilo de fondo, sin decodificar mientras se graba, y cada cuadro descartado se libera al instante (`recycle`). En el caso normal (primer cuadro bueno) cuesta lo mismo que antes.
- **Falta probar:** videos nuevos, viejos, muy cortos (<1,5 s), y de juegos oscuros; que no se note más lenta la primera carga de la biblioteca con muchos videos.

---

# RecLite 3.1 (parche capturas 2) — tarjetas más pequeñas y etiqueta de galería rediseñada

No se compiló ni se probó en un teléfono.

- **Tarjetas más pequeñas:** la miniatura baja de proporción 1.55 a 1.3 (alto/ancho) y el pie con texto desapareció: ahora solo lleva los botones, más bajos (36 dp, iconos de 18 dp). Cada tarjeta mide bastante menos y caben más capturas en pantalla.
- **«En la galería» rediseñado:** ya no es una línea de texto larga. Es un chip de cristal oscuro arriba a la izquierda de la miniatura, con un visto dentro de un círculo del color principal. Texto nuevo corto «En la galería» (fila nueva en `lang.txt`: en «In gallery», pt «Na galeria»). Aparece solo si la captura tiene copia en la galería y se actualiza al guardar, como antes.
- **Peso · fecha** pasaron a un degradado suave en la parte baja de la miniatura (una sola vista con fondo degradado, sin imágenes extra).
- **Esquinas** de la tarjeta de 22 a 20 dp.
- **Memoria:** las miniaturas bajan de 300 a 260 px de ancho (~170 KB c/u); la caché sigue limitada a 4 MB. Menos vistas por tarjeta que antes (se quitó el pie de texto).
- **Falta probar:** cómo se ve el chip y el degradado con los distintos temas, y la altura de las tarjetas en pantallas pequeñas.

---

# RecLite 3.1 (parche capturas) — pestaña Capturas rediseñada y transición nueva del visor

Pedido del dueño: quitar la transición fea al abrir una captura y rediseñar las tarjetas de la pestaña Capturas. No se compiló ni se probó en un teléfono.

- **Tarjetas unidas en 2 columnas (`MainActivity.shotCell`):** cada captura es una sola tarjeta con esquinas redondas: miniatura grande arriba, «Guardado en la galería» como etiqueta sobre la miniatura (como en la imagen del dueño), y abajo peso · fecha y tres botones pequeños (Guardar, Compartir, Borrar). Reemplaza a `shotCard`.
- **Se quitó el ojo:** tocar la miniatura abre el visor a pantalla completa con todas sus funciones (Editar, Galería, Compartir, Borrar, zoom). Mantener pulsado sigue activando la selección múltiple, y en selección las tarjetas se marcan igual que antes.
- **Transición nueva:** al abrir, la ventana crece desde la propia miniatura (`ActivityOptions.makeScaleUpAnimation`, la anima el sistema); en el visor el fondo oscuro está desde el primer cuadro (antes había un destello gris), la imagen aparece con un acercamiento corto (alpha + escala 0.94→1) y los botones entran deslizándose una vez. Al salir: desvanecer + encoger un poco (`res/anim/shot_out.xml`, 200 ms; si el recurso no existe usa el desvanecer del sistema). Todo es alpha/escala, que va por la GPU sin trabajo extra.
- **Más liviano:** ya no se lee la cabecera de cada PNG en el hilo principal para mostrar las medidas (se quitó la línea de medidas de la tarjeta; el visor las sigue mostrando).
- **Memoria:** las miniaturas suben de 220 a 300 px de ancho para verse nítidas en tarjetas de 2 columnas (~290 KB c/u), pero la caché sigue limitada a 4 MB, así que el techo de RAM de las miniaturas no cambia; solo caben menos a la vez.
- **Sin textos nuevos:** se reutilizan los de siempre (`lang.txt` sin cambios).
- **Falta probar:** que la tarjeta se vea bien con distintos temas y tamaños de pantalla, la animación al abrir/cerrar en el teléfono, selección múltiple, y medir la RAM de la pestaña con muchas capturas.

---

# RecLite 3.1 (parche bola) — márgenes de la bola rediseñados

Pedido del dueño: que la bola se adapte a cualquier pantalla, nunca se pegue ni se esconda arriba/abajo, y solo se pegue a los lados. Solo se tocó `FloatService.java`. No se compiló ni se probó en un teléfono.

- **Margen arriba y abajo:** vertical → no llega a la cámara/barra de estado ni a los controles de gestos o botones; horizontal → no se pega abajo. Siempre queda un aire extra (6 dp arriba, 10 dp abajo) sobre lo que declara el sistema, con mínimos por si el teléfono declara 0.
- **Lados:** la bola sigue pegándose al borde izquierdo/derecho. Las ventanas ahora usan `layoutInDisplayCutoutMode` (Android 9+) para poder llegar al borde lateral aunque haya cámara/notch en horizontal.
- **Medidas:** Android 11+ usa `systemBars + displayCutout` y la zona de gestos obligatoria; Android 5-10 usa las alturas del sistema (en horizontal los botones de 3 teclas van al costado, no cuentan abajo). Se guardan por «resolución + DPI» en la clave nueva `geo2_` (la anterior `geo_` ya no se usa, así que un valor mal calculado antes no se queda pegado).
- **Rango útil precalculado:** `yLo/yHi` (bola) y `mLo/mHi` (menú abierto) se calculan una vez por pantalla. Al arrastrar solo se compara con esos números: cero objetos nuevos, cero RAM extra. Si la pantalla es tan baja que no cabe, se centra en vez de salirse.
- **Altura relativa al rango:** la posición se guarda como 0–1 dentro del rango útil (`ball_r_<orientación>`), no como «y / alto». Al girar o cambiar de pantalla conserva su sitio relativo y nunca queda fuera. La posición vieja (`ball_f_`) se convierte sola la primera vez.
- **Sin cambios visuales:** mismos tamaños, colores y animaciones. Sin versión nueva.
- **Falta probar:** vertical y horizontal con notch, con gestos y con 3 botones; abrir el menú cerca de arriba y abajo; girar con la bola arriba/abajo.

---

# RecLite 3.1 — «Guardado en la galería» también en las capturas

`versionName 3.1` · `versionCode 40`. No se compiló ni se probó en un teléfono: prueba en un equipo real antes de publicar.

- **Capturas (Biblioteca):** cada captura que ya tiene copia en Pictures/GrabaPantalla muestra «Guardado en la galería» en su tarjeta, igual que los videos. Usa una copia del mismo motor (`Media.inGalleryImg`, una sola consulta para todas las celdas). Si borras la copia en la galería, la etiqueta desaparece al volver a abrir la pestaña; si guardas con el botón Guardar, aparece al instante.
- **Pestaña Capturas rediseñada:** ahora es una lista de tarjetas como la de videos (miniatura, medidas, peso y fecha, «Guardado en la galería» en texto claro y botones Ver, Guardar en la galería, Compartir y Borrar). Mantiene selección múltiple, «Copiar todo» y mantener pulsado para seleccionar; no se agregó ninguna función nueva. Reemplaza a la cuadrícula de 3 columnas.
- **Se quitó** el aviso flotante «Captura guardada en la galería» de la primera versión de este parche.
- **Versión:** sube a 3.1 (`versionCode 40`).

- **Bola flotante (se adapta a la pantalla):** en horizontal se pega al borde izquierdo o derecho de toda la pantalla (sin dejar margen por el notch) y nunca abajo. En vertical llega hasta justo debajo de la barra de estado/cámara y hasta justo encima de los controles de gestos. Si abres el menú cerca de un borde, la bola se corre lo justo para que el menú quepa y vuelve a su sitio al cerrarlo. Cada orientación recuerda su propio lado y su propia altura. Las medidas de la pantalla se guardan con la firma «resolución + DPI» y solo se recalculan cuando esa firma cambia; si cambia el DPI, la bola se reconstruye con el nuevo tamaño.
---

# RecLite 3.0 (parche 5) — «Guardado en la galería» y aviso de la bola

El dueño pidió expresamente estas dos funciones (es la excepción a "no agregar funciones"). No se compiló ni se probó en un teléfono.

- **Biblioteca:** cada video que ya tiene copia en Movies/GrabaPantalla muestra «Guardado en la galería» (texto pequeño en el color principal). Se consulta una sola vez para todas las tarjetas (en segundo plano, sin frenar la lista) y se actualiza solo al duplicar un video. Se compara por nombre de archivo: si renombras el video en RecLite después de copiarlo, ya no se reconoce.
- **Bola flotante (Ajustes y tutorial):** ventanita roja «Recomendado para gama alta» con la nota «No se recomienda activarla en gama media ni gama baja: puede sumar retraso al jugar.» Traducida a inglés y portugués.
- **Documentación:** nueva `docs_ia/08_SUGERENCIAS.md` con ideas de funciones y mejoras técnicas.

---

# RecLite 3.0 (parche 4) — bola flotante más liviana (menos capas sobre el juego)

Solo cambios técnicos, nada visual. No se compiló ni se midió en un teléfono: compila y prueba jugando con la bola activa y desactivada.

- **Ventana del menú sin capa mientras está cerrado (`FloatService`):** la bola usa dos ventanas encima del juego: la bola y una ventana de menú de 1×1 px que antes estaba siempre visible. Cada ventana extra es una capa más que el sistema debe componer con la GPU, y con más capas el juego deja de ir "directo a pantalla", lo que añade trabajo y retraso de entrada. Ahora esa ventana se pone con transparencia total (`alpha 0`) cuando el menú está cerrado, así el sistema la ignora; se vuelve visible solo al abrir el menú. La ventana sigue creada: el orden (debajo de la bola) y la rapidez al abrir no cambian.
- **Menos llamadas al sistema:** `updateViewLayout` (una llamada entre procesos + un cambio de capa) ya no se repite cuando posición, tamaño y flags son los mismos que ya tiene el sistema (`updRoot`/`updMenu`).

---

# RecLite 3.0 (parche 3) — menos CPU mientras juegas y grabas

Solo cambios técnicos, nada visual. No se compiló ni se midió en un teléfono: compila y prueba jugando y grabando antes de publicar.

- **Audio (`Pipe`):** el hilo de audio (de prioridad alta) lee bloques de 2048 cuadros en vez de 1024: despierta la mitad de veces por segundo. La sincronía no cambia (la hora del audio sale de contar muestras).
- **Hilo de video (`Pipe`):** prioridad de primer plano en vez de la de "dibujo de pantalla", para no quitarle turnos al hilo de render del juego.
- **Bola flotante:** con la bola escondida (lo normal al grabar un juego) ya no se actualiza el reloj ni se redibuja su ventana cada segundo, y su reloj interno pasa a 3 s (se entera al instante de que paraste por `poke()`). Al sacar la bola del borde el cronómetro se pone al día en el momento.
- **RecorderService:** el aviso de cada segundo ya no despierta a la bola (solo a la pantalla si está abierta); la bola se despierta únicamente cuando cambia el estado (grabar / pausar / parar).

---

# RecLite 3.0 (parche 2) — auditoría, menos RAM, bola por eventos

Solo cambios técnicos; no se cambió nada visual. Se comprobó que el código parsea (javac, comparando contra el original); **no** se pudo compilar ni probar en un teléfono, y la RAM **no** se pudo medir: compila, prueba y mide (`docs_ia/07_MEDIR_RAM.md`) antes de publicar. Informe completo en `docs_ia/05_INFORME_AUDITORIA.md`.

## Panel de anuncios nuevo, TikTok y más opciones (28/12/2026)

- anuncios.html rehecho para teléfono: vista previa fija, controles para tocar, pestañas, vista "en teléfono".
- Videos de TikTok con portada y botón de reproducir (se abre en TikTok).
- Opciones nuevas: ocultar ícono, color de la ventana, flecha del botón, lista con o sin tarjeta, oscurecido.
- La app necesita compilarse de nuevo para ver TikTok y las opciones nuevas. Sin compilar ni probar en un teléfono.

## Icono de bienvenida y anuncios de prueba (28/12/2026)

- Tutorial, primer paso: destellos de bienvenida, con el mismo color que los demás iconos.
- 34 anuncios de prueba (solo versión 3.2, hasta el 04/01/2027).

## Vuelta al estilo original con borde en la etiqueta (27/12/2026)

- Se quitó la cabecera en tarjeta. Fondo por defecto: el del archivo original.
- "Novedad" y las demás etiquetas: borde suave del mismo color.
- Título repartido en líneas parejas. Opciones nuevas: borde del anuncio, borde de la imagen y color de la firma.
- Sin compilar ni probar en un teléfono.

## Anuncios en tarjeta, más personalización y logo en el tutorial (27/12/2026)

- Tutorial, primer paso: el mismo logo de la esquina de la pantalla principal, con la onda detrás.
- Anuncios: la cabecera es una tarjeta redondeada sin desvanecido ("Clásico", "Fundido", "Suave" y "En todo el anuncio" siguen como opciones).
- Opciones nuevas en la app y el panel: tamaño del ícono, color del título, estilo de etiqueta, alineación y tarjeta del mensaje, posición y tamaño de la imagen, espaciado.
- Sin compilar ni probar en un teléfono (aquí no hay SDK de Android).

## RAM
- **Media / Shots:** las caches de miniaturas ahora se limitan por **bytes** (2,5 MB y 4 MB), no por cantidad.
- **MainActivity:** al ocultarse la app se suelta TODA la pantalla (antes solo la Biblioteca) y se arregló una fuga: las tarjetas seguían retenidas en `cardMap`. Al volver se reconstruye en el mismo punto de la lista.
- **ShotViewer / ShotEditor:** tope de decodificación ~6 MP (antes 12 y 8 MP).
- **EditView:** deshacer guarda como máximo 3 recortes (antes todos, cada uno con la imagen entera).

## Menos lag y menos tirones
- **Pipe:** el envoltorio `ByteBuffer` de cada muestra se reutiliza (antes uno nuevo por muestra).
- **RecButton:** en pausa el anillo ya no redibuja 30 veces por segundo.
- **VideoPlayer:** un solo `Runnable` por tick y el texto del tiempo solo cambia cuando cambia el segundo.

## Bola flotante
- Ahora se entera por eventos (`RecorderService.fire()` → `FloatService.poke()`); el reloj de seguridad pasó de 2–3 s a 5 s (15 s con pantalla apagada). Estados activos siguen a 0,5–1 s.

## Seguridad
- **Downloader:** solo https y solo GitHub (revisado en cada redirección); compara la firma del APK con la de la app instalada antes de ofrecer instalarlo.
- **Updater:** solo https y respuesta máx. 4 MB.
- **Manifest:** `usesCleartextTraffic="false"`.

## Documentación
- Carpeta **`docs_ia/`** con la arquitectura, los motores, las reglas, el informe de auditoría, un prompt largo para otra IA y cómo medir la RAM.

## Pendiente (necesita teléfono o decisión tuya)
Firma de release propia, R8, `foregroundServiceType` en la bola antes de subir a targetSdk 34, medir la RAM real, `TrimEditor.tick`. Detalle en `docs_ia/05_INFORME_AUDITORIA.md`.

---

# RecLite 3.0 — actualizaciones dentro de la app (recuperado de la 2.8)

La 3.0 había perdido la descarga e instalación automática que ya tenía la 2.8. Se volvió a agregar:

- **Downloader.java** y **DlBar.java** (de la 2.8): descarga el APK dentro de la app, con porcentaje, barra animada, velocidad, tiempo restante y pasos Descargar → Verificar → Instalar. Revisa espacio libre, corte de internet, que el APK sea de RecLite y más nuevo que el instalado.
- **MainActivity:** el aviso "Nuevo parche" ahora abre el menú de descarga (dice "Instalar ahora" si ya se bajó), el historial de versiones baja las nuevas dentro de la app, y se limpia el APK viejo cuando ya estás en la última versión. Cancelar, Reintentar, Abrir en el navegador y botón "Dar permiso" incluidos.
- **VideoProvider:** ahora también entrega el APK al instalador de Android (`content://.../upd/`), sin romper capturas ni videos.
- **AndroidManifest:** se agregó `REQUEST_INSTALL_PACKAGES`. **Sin este permiso Android no deja instalar APK desde la app** (en la 3.0 faltaba).
- **lang.txt:** textos nuevos traducidos a inglés y portugués.
- Notas de publicación (`COMO_PUBLICAR_VERSION.md`) actualizadas.

No se pudo compilar aquí: compila y prueba antes de publicar. Para probar el instalador interno, publica un release de prueba (ej. `v3.1`) con un APK de `versionCode` mayor y firmado con la misma clave.

---

# RecLite 3.0 (parche de optimización) — menos RAM, menos tirones, menos lag

Solo cambios técnicos: **no se cambió nada visual**. Se comprobó que el código parsea; **no** se pudo compilar ni probar en un teléfono aquí: compila y prueba en tu equipo antes de publicar.

## Grabación (menos tirones)
- **Pipe.java:** el hilo de video ya no espera al disco. Antes revisaba el estado del audio tomando el mismo candado que usa el hilo escritor mientras escribe al disco; si el disco tardaba, el codificador dejaba de vaciarse y se perdían cuadros. Ahora, con el archivo ya iniciado, ese chequeo no toma ningún candado.
- **Cero basura por cuadro:** los búferes de cada muestra (y su objeto) se reutilizan; antes se creaba uno nuevo por cada cuadro. Menos pausas del recolector de basura mientras juegas y grabas.
- **Menos RAM del pool de búferes:** tope de 8 MB (4 MB en gama baja) en vez de hasta 40 búferes sin límite.
- Hilo escritor con prioridad de primer plano: si el juego acapara la CPU, el escritor no se atrasa y la cola no se llena.
- Sin cuadros B en el codificador (Android 10+): menos latencia y marcas de tiempo siempre en orden. Si el equipo no lo admite, se ignora.

## Menos lag al tocar la interfaz
- **Biblioteca / pantalla principal:** la lista de archivos se ordenaba consultando la fecha de cada archivo al disco en cada comparación (n·log n llamadas en el hilo de la interfaz). Ahora se lee una vez por archivo (`Media.byNewest`, también usado por capturas).
- La firma de pantalla (`calcSig`, se calcula al volver a la app) mira las 40 grabaciones y 30 capturas más nuevas en vez de 200 y 100 archivos.
- `Cfg.dir()` recuerda la carpeta de grabaciones (antes preguntaba al sistema y hacía `mkdirs` en cada llamada).
- `Theme`: el color del fondo de pantalla (Android 8.1–11) se pide al sistema como máximo cada 10 s, no en cada `onResume`.

## Bola flotante
- El cronómetro ya no cambia el tamaño del texto cada segundo (eso forzaba una medición del texto cada segundo).
- Al arrastrar, solo se avisa al sistema si la posición cambió de verdad.
- Con la pantalla apagada y sin grabar, el reloj interno despierta cada 6 s (antes 2 s).

## RAM
- **L.java:** en español el diccionario de idiomas (`lang.txt`, 57 KB de texto) ya no se carga; solo se carga si usas inglés/portugués.

### Archivos modificados
`Pipe`, `FloatService`, `Media`, `Shots`, `Cfg`, `L`, `Theme`, `MainActivity` (solo `calcSig`).

---

# RecLite 3.0 — Capturas más rápidas, biblioteca nueva y editor a pantalla completa

`versionName 3.0` · `versionCode 39`. Compila sin errores contra Android 33 (se verificó la compilación aquí; **no** se probó en un teléfono: prueba en un equipo real antes de publicar).

> **Motor de grabación intacto:** `Pipe.java` y `RecorderService.java` no se tocaron.

## 1. Bola flotante
- La bola en reposo vuelve al **gris-violeta oscuro del tema (#36343B)** con el teléfono claro (#E6E0E9) y el punto rojo, como en tu captura. Sigue poniéndose roja al grabar y ámbar en pausa. Para cambiarlo: `FloatService.BALL_COLOR`.

## 2. Tomar captura: casi instantánea
Antes pasaban ~0,8 s de esperas antes de tomar el cuadro y luego se guardaba el PNG antes de avisar. Ahora:
- El menú se cierra **sin animación** y la bola se esconde al instante (70 ms de margen en vez de 420 ms).
- Con el permiso ya concedido, el servicio de captura arranca **sin espera** (antes 250 ms). Solo la primera vez, tras el aviso del sistema, espera 280 ms.
- Espera tras el primer cuadro: **100 ms** (antes 160 ms). Está en `ShotEngine.SETTLE_MS`; si alguna captura saliera negra en tu equipo, súbela a 120–150.
- La **confirmación (visto bueno en la bola) sale en cuanto el cuadro está en memoria**; el PNG se guarda después, en segundo plano. La pantalla virtual se suelta antes de guardar.
- El archivo se escribe como temporal y se renombra: la biblioteca **nunca ve una captura a medias** (era la miniatura vacía de la captura del medio). Los archivos vacíos se ignoran.

## 3. Biblioteca › Capturas (rediseñada)
- Tarjeta superior limpia, **sin cifras técnicas**: solo cuántas capturas hay.
- Dos **cuadrados**: **Copiar todo** (a la galería, sin duplicar las que ya están) y **Seleccionar**.
- **Selección múltiple**: cuadrados *Todo/Ninguna · Guardar · Compartir · Borrar*, con marco y marca animada en cada captura. También se entra manteniendo pulsada una captura.
- Cuadrícula **vertical** de 3 columnas: se ve casi toda la captura (antes se recortaba a cuadrado). Miniaturas en RGB_565 (la mitad de RAM).
- Si una miniatura no carga, se ve un icono en vez de un cuadro vacío.

## 4. Visor
- Nuevo botón **Galería**: guarda la captura en `Pictures/GrabaPantalla` (no duplica si ya está).

## 5. Editor de capturas
- **Sin franjas a los lados:** el lienzo ocupa toda la pantalla, ya no hay barras de color distinto, y la barra de arriba y el panel de abajo son pequeños y flotan; la imagen se ajusta al espacio libre. Botón **llenar ancho** para ocupar todo el ancho (te mueves con dos dedos).
- **Plantillas de recorte:** Libre · Sin barras (quita la barra de estado y la de navegación) · 1:1 · 4:5 · 3:4 · 9:16 · 16:9 · 4:3 · 3:2. Al arrastrar bordes o esquinas se **mantiene la proporción**.
- Interfaz más ligera: pestañas Dibujar/Recortar arriba, un solo panel compacto abajo, sin sombras ni efectos pesados.

### Archivos
- Modificados: `FloatService`, `ShotEngine`, `ShotService`, `BallActivity`, `Shots`, `MainActivity`, `ShotViewer`, `ShotEditor`, `EditView`, `assets/lang.txt`, `app/build.gradle`.

---

# RecLite 3.1 — Bola de color y mini editor de capturas

`versionName 3.1` · `versionCode 38`. Compila sin errores contra Android 33 (se probó la compilación aquí; **no** se probó en un teléfono: prueba en un equipo real antes de publicar).

> **Motor de grabación intacto:** `Pipe.java` y `RecorderService.java` no se tocaron.

## 1. Bola flotante
- **Color:** la bola en reposo ahora es del **color principal del tema** (el morado del logo) con el teléfono oscuro encima, en vez de gris. Sigue poniéndose roja al grabar y ámbar en pausa. Para otro color: `FloatService.BALL_COLOR = 0xFFRRGGBB` (el dibujo cambia solo a oscuro o blanco para verse bien).
- **Servicio en primer plano:** la bola ya vivía en un servicio, pero normal; en gama baja Android podía cerrarlo mientras jugabas. Ahora es de primer plano con un aviso mínimo (sin sonido, con botón «Quitar»). **No gasta menos ni da menos lag por sí solo; lo que hace es que no se cierre.**
- **Menos trabajo:** al arrastrar solo se mueve la ventana de la bola (antes también la del menú, en cada cuadro); el reloj interno va cada 2 s en reposo, cada 3 s con RecLite abierta y cada 1 s solo cuando pasa algo.

## 2. Capturas: visor propio
- Tocar una captura abre un **visor a pantalla completa** (ya no sale la galería del teléfono).
- **Zoom** pellizcando, arrastrar para moverte, **doble toque** para acercar / volver. Un toque esconde o muestra los botones.
- Abajo: **Editar · Compartir · Borrar** (Borrar pide confirmación; la copia de la galería no se borra).
- Carga la imagen reducida si es enorme y la suelta al salir (poca RAM).

## 3. Capturas: mini editor
- **Dibujar:** pincel y marcador (semitransparente), 6 colores, grosor, **Deshacer**. Con dos dedos haces zoom para dibujar con precisión.
- **Recortar:** recuadro libre con 8 manijas, cuadrícula de tercios y tamaño en píxeles; «Aplicar recorte» y «Restablecer».
- **Guardar:** «Guardar copia» (el original no se toca) o «Reemplazar original» (escribe a un archivo temporal primero, así no se pierde nada si falla).
- Los trazos se guardan como líneas y se pintan al guardar: Deshacer es instantáneo.

### Archivos
- Nuevos: `ShotViewer.java`, `ShotEditor.java`, `EditView.java`, `ZoomView.java`, `ShotUi.java`.
- Modificados: `FloatService.java`, `BallGlyph.java`, `IconView.java` (iconos Deshacer y Marcador), `Shots.java` (no pisa un archivo del mismo segundo), `MainActivity.java`, `AndroidManifest.xml`, `assets/lang.txt`, `app/build.gradle`.

---

# RecLite 3.0 — Manual de cambios

`versionName 3.0` · `versionCode 37` (se mantiene en 37 para que se instale encima de la versión anterior sin problemas).

> **Importante:** no se pudo compilar aquí (no hay Android SDK) ni probar en un teléfono. Compila en AIDE/Gradle y prueba en un equipo real antes de publicar. Si algo no compila, mándame el error.
>
> **Motor de grabación intacto:** `Pipe.java` y `RecorderService.java` son idénticos a los originales. No se bajó ninguna calidad de grabación; los perfiles solo eligen valores que la app ya soportaba.

## Índice
1. Copiar a la galería = duplicar, con confirmación
2. Anillo de espacio libre
3. Recortar, rehecho
4. Avisos al borrar
5. Optimización (menos RAM y CPU)
6. Informe de soporte mejorado
7. Animaciones nuevas
8. Perfiles Alto / Medio / Bajo en el perfil recomendado
9. Archivos nuevos y modificados
10. Pruebas rápidas antes de publicar
11. Historial: cambios de la 2.9

---

## 1. Copiar a la galería = duplicar, con confirmación
- El botón de la galería (en cada video) ya no copia directo: sale **«¿Duplicar el video?»** explicando que se hace una copia en `Movies/GrabaPantalla`, que el original se queda en RecLite y cuánto espacio ocupará. Hay que tocar **Confirmar**.
- «Copiar todo a la galería» también pide confirmación y dice cuánto se duplicará y cuánto te quedará libre.
- Si no hay espacio suficiente (tamaño del video + 64 MB de margen), avisa cuánto falta y no empieza.
- El ajuste automático **Copiar a la galería** ahora dice claramente que duplica el video.

## 2. Anillo de espacio libre
- Anillo animado con el **% de espacio que te queda** en el centro (ej. 87 % libre). Se llena al abrir la pantalla.
- Aparece en **Grabar** (tarjeta «Espacio en tu teléfono», con «X GB libres de Y GB») y en **Biblioteca** (arriba a la derecha).
- Cambia de color: color del tema normal, **ámbar** con menos de 25 % libre, **rojo** con menos de 10 %.

## 3. Recortar, rehecho (`TrimEditor.java`)
- Pantalla completa con **vista previa** del video y **línea de tiempo con miniaturas**.
- Dos **manijas** (Inicio y Fin) que se arrastran; al moverlas se ve el cuadro exacto. Una línea blanca marca la reproducción y se puede tocar/arrastrar.
- **Reproduce solo la parte elegida** y se detiene al llegar al final.
- Botones **−1 s / +1 s** (para el extremo seleccionado), **Inicio aquí** y **Fin aquí** (toman la posición de la reproducción).
- El inicio se ajusta al **cuadro clave más cercano**, así lo que ves es exactamente lo que se guarda (sigue sin recodificar: rápido y sin perder calidad).
- Muestra Inicio, Fin, Duración y el **tamaño estimado** del resultado.
- **Barra de avance** mientras guarda.
- **Guardar copia** (el original no se toca) o **Reemplazar el original** (pide confirmación y solo cambia el original cuando el recorte ya quedó bien escrito).
- `Trim.java`: ahora informa el avance y puede leer los cuadros clave.

## 4. Avisos al borrar
- Al borrar una grabación (una o varias) el aviso dice que **se borra solo desde RecLite** y que, si la guardaste en la galería, **esa copia NO se borra** del almacenamiento.
- Después de borrar sale un mensaje con lo mismo.

### Archivos nuevos / tocados
- Nuevos: `StorageRing.java`, `TrimEditor.java`. Modificados: `MainActivity.java`, `Trim.java`, `assets/lang.txt` (textos nuevos en es/en/pt), `app/build.gradle` (versión).
- Se quitaron los dos deslizadores viejos de recorte.

---

## 5. Optimización y 6. Informe de soporte
> **Recordatorio — no se tocó nada de la grabación:** `Pipe.java` y `RecorderService.java` quedan exactamente igual (mismo motor, misma calidad, mismos fps y bitrate). Todo lo de abajo es de la interfaz de la app.

#### A. Menos RAM cuando te vas a jugar
- Al dejar de verse la app (`onTrimMemory`), se **sueltan las miniaturas** de la Biblioteca y se vacía la caché; al volver se reconstruyen solas.
- Miniaturas de **160 px** (antes 180) y caché de **40** entradas (antes 64): ~35 % menos memoria de imágenes.
- El hilo que lee miniaturas **se apaga solo** tras 8 s sin trabajo (antes quedaba dormido ocupando memoria).

#### B. Menos CPU
- La pantalla Grabar ya **no repinta cada segundo** lo que no cambió (estado, colores, textos): solo el reloj. Menos objetos creados y menos recálculos de diseño mientras se graba con la app a la vista.
- Los colores Material You ya no usan reflexión en cada vez que abres la app: los ids y métodos se buscan **una sola vez**.
- El editor de recorte refresca la pantalla cada 250 ms cuando está quieto (antes 60 ms siempre).
- El **informe de soporte** ya no arma todo en el hilo de la pantalla (antes leía codificadores y archivos al abrirlo y al enviar, y podía trabar un instante).

#### C. Informe de soporte (mejor y más claro)
- **Resumen al principio** del correo: tipo y frecuencia, teléfono, Android, RAM, gama, versión de RecLite y calidad con la que graba.
- **Revisión automática**: lista las posibles causas que detecta solo (poca RAM o poco espacio, batería caliente, ahorro de batería, temperatura del sistema, falta de «segundo plano», permisos sin dar, grabaciones sin cerrar, errores recientes…) o «Nada raro detectado».
- Datos nuevos: ROM y procesador, frecuencias de pantalla que admite, batería (%, carga, temperatura), ahorro de energía, memoria libre y **memoria que usa RecLite**, núcleos, fecha de instalación/actualización y de dónde se instaló.
- **Videos**: cantidad y peso, datos técnicos (resolución, duración, Mbps, antigüedad) de los 3 últimos —sin nombres—, y si hay restos sin cerrar, copias de rescate o videos reparados.
- **Errores recientes** separados de los eventos, con la pila de llamadas en líneas.
- Secciones con títulos (━━ ... ━━) para leerlo rápido.
- La vista previa «Ver todo lo que se envía» muestra el mismo texto que se envía, en letra de ancho fijo, y solo se arma si la abres.
- Sigue sin incluir datos personales ni tus videos.

#### Archivos tocados
`Report.java`, `MainActivity.java`, `Media.java`, `Theme.java`, `TrimEditor.java`, `assets/lang.txt`, `app/build.gradle`.

#### Idea que NO activé (por seguridad, sin poder probar)
- `minifyEnabled true` / `shrinkResources true` en `app/build.gradle` reduciría el APK y las clases cargadas, pero conviene probarlo en un equipo antes de publicarlo.

---

## 7. Animaciones nuevas (ligeras)
> Solo se animan **transparencia, escala y desplazamiento** (lo más barato para la GPU, sin recalcular el diseño salvo al cerrar el hueco de una tarjeta borrada). En equipos modestos (`Cfg.lowEnd`) las más vistosas se apagan solas, y todas respetan la escala de animaciones del sistema. No hay animaciones infinitas nuevas y nada toca la grabación.

- **Barra inferior:** al abrir la app sube desde abajo con un fundido.
- **Chip de estado (Listo / Grabando / En pausa):** rebota cuando cambia.
- **Biblioteca:**
  - el contador de videos **sube de 0 al total**;
  - las miniaturas que cargan tarde **aparecen con un fundido**;
  - al **borrar** un video la tarjeta sale deslizando, se desvanece y las demás suben a su lugar;
  - al borrar varios, las tarjetas se van **una tras otra**;
  - en selección múltiple aparece una **marca ✓ con rebote** sobre la miniatura, el color de la tarjeta cambia **con transición** y el botón «Borrar (n)» da un toque al cambiar el número;
  - el icono de «Aún no hay grabaciones» entra con un pequeño giro.
- **Avisos (Pill):** entran subiendo un poco, creciendo y apareciendo.
- **Editor de recorte:** el video aparece con zoom suave, el panel sube desde abajo, el botón de reproducir entra con rebote y las miniaturas de la línea de tiempo salen con fundido.
- Ya existentes (sin cambios): transición entre pestañas, entrada escalonada de bloques, interruptores, chips, diálogos, botón de grabar, anillo de espacio.

#### Archivos tocados
`MainActivity.java`, `Pill.java`, `TrimEditor.java`, `app/build.gradle`.

---

## 8. Perfiles Alto / Medio / Bajo
La pantalla principal, el tutorial y el primer arranque quedan **exactamente como antes** (no se toca nada ahí). El algoritmo solo trabaja cuando tocas **Ajustes → Prueba de rendimiento**:

1. Se hace la prueba real del codificador (igual que antes).
2. Aparece la ventana **"Perfiles recomendados para tu teléfono"** con 3 perfiles hechos para tu equipo: **Alto, Medio y Bajo**, cada uno con sus valores (resolución, fps, calidad…).
3. El mejor para tu teléfono sale marcado como **Recomendado** y preseleccionado. Si la prueba mostró que tu equipo no aguanta ese nivel, la recomendación baja a uno más ligero.
4. Eliges uno y tocas **Aplicar y guardar**: se aplica y se guarda en "Mis perfiles" como "Equipo Alto/Medio/Bajo".

#### Algoritmo de clase del equipo (`Cfg.deviceClass`)
Suma puntos y clasifica el teléfono en **Entrada · Básica · Media · Alta · Premium**: RAM (0–38), núcleos (0/3/6), frecuencia de CPU (0–19), familia del chip (−8/0/+8), codificador por hardware (−15 a +4), Hz de pantalla (+1/+3) y versión de Android (−3 a +2).
Reglas duras: sin codificador por hardware = Entrada; Android Go (poca RAM) = máximo Básica.
Cada clase tiene su tabla Alto/Medio/Bajo (`Cfg.CLASS_TABLE`), ajustada a lo que el codificador y la pantalla soportan (`Cfg.adjust`).

> El motor de grabación (`Pipe.java`, `RecorderService.java`) no cambió.

#### Archivos tocados
`Cfg.java` (algoritmo y tablas), `MainActivity.java` (ventana `showRecProfiles`, etiqueta "Recomendado" en `ProfView`), `Report.java` (el informe de soporte incluye clase y perfiles del equipo), `assets/lang.txt`, `app/build.gradle`.

---

## 9. Resumen de archivos
- **Nuevos:** `StorageRing.java`, `TrimEditor.java`, `Theme.java`, `Pill.java`, `Media.java`.
- **Modificados:** `MainActivity.java`, `Cfg.java`, `Report.java`, `Trim.java`, `assets/lang.txt` (textos en es/en/pt), `app/build.gradle`.
- **Sin cambios:** `Pipe.java`, `RecorderService.java`.

## 10. Pruebas rápidas antes de publicar
1. Abrir la app: la pantalla Grabar debe verse igual que antes (sin sección de perfiles); el anillo de espacio se llena.
2. Grabar 30 s y ver que el video se guarda y abre normal.
3. Biblioteca → Copiar a la galería: debe pedir confirmación. Borrar: debe mostrar el aviso.
4. Recortar un video con el editor nuevo y guardar copia.
5. Ajustes → Prueba de rendimiento → debe salir la ventana con Alto/Medio/Bajo y uno marcado «Recomendado».
6. Ajustes → Soporte → Enviar un informe: revisar el resumen y la vista previa.

---

# Cambios de la 2.9


## 1. Notificaciones con un solo toque
- Antes, el botón **Conceder** mandaba a Ajustes. La causa era `targetSdk 28`, con el que Android 13+ no muestra el aviso del permiso.
- Ahora `targetSdk` es **33**: el botón muestra el aviso del sistema y con *Permitir* queda activo.
- Si ya lo rechazaste dos veces (Android no deja preguntar otra vez) o las apagaste en el sistema, abre directo el interruptor de notificaciones de RecLite, no la lista general de Ajustes.
- Si apagas las notificaciones desde Ajustes, RecLite lo detecta y vuelve a mostrar el botón.

## 2. Ejecutar en segundo plano en un toque
- Ajustes → **Ejecutar en segundo plano** → botón **Activar**: aparece el aviso del sistema y con *Permitir* queda listo. Después la tarjeta dice **Activado**.
- El aviso de la primera grabación usa el mismo botón y, si lo aceptas, la grabación sigue sola.
- Si el fabricante bloquea ese aviso, se abre la lista de batería del sistema.
- Nuevo permiso en el manifest: `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (Google Play lo restringe; para APK en GitHub no hay problema).

## 3. Prueba de rendimiento
- Ajustes → Tu equipo → **Prueba de rendimiento**: mide el teléfono, crea un perfil personalizado «Equipo: gama baja / media / alta», lo aplica y lo guarda en **Mis perfiles**.
- Detecta la gama por RAM, núcleos, CPU y codificador por hardware, y prueba ~2 s por escalón de calidad (de nativa a 320p) hasta encontrar el primero que el equipo sostiene.
- En gama baja usa H.264, un escalón menos de bitrate y calidad «Baja», para dejar margen al juego.
- «Mis perfiles» admite 6; si están llenos, el perfil se aplica igual y avisa que no se guardó.

## 4. Soporte por correo
- Ajustes → **Soporte** → **Enviar un informe**: tipo de problema, descripción (mínimo 10 caracteres), qué hacías, cada cuánto pasa y contacto (opcional).
- Hasta **4 fotos o videos**. Si pesan más de 25 MB, Gmail ofrece subirlos a Drive.
- Se puede ver todo lo que se envía antes de mandar. Se abre tu app de correo con el informe escrito y también se copia al portapapeles.
- Se adjunta solo: equipo, gama detectada, ajustes de RecLite (siempre en español), estado de RecLite, tus perfiles (solo números, sin nombres), permisos, lo que puede grabar el equipo y los últimos ~24 eventos del registro.
- No incluye datos personales ni videos.
- Reemplaza a «Enviar informe de errores», que se eliminó.

## 5. Video dañado que no abre
- **Archivo temporal `.part`:** se renombra a `.mp4` solo cuando se comprueba que abre bien. Un video a medias no aparece en la biblioteca.
- **Verificación al terminar:** si el archivo no abre bien, no se deja un video roto.
- **Copia de rescate (`.rlj`):** se guarda en paralelo una copia de los cuadros. Si el cierre falla, el video se reconstruye solo y avisa «se reparó automáticamente».
- **Recuperación:** si Android cerró la app grabando, al abrir RecLite se repara y queda como `GP_xxx_recuperado.mp4`.
- Ajustes → **Copia de rescate**: se puede desactivar (escribe casi el doble en disco).

## 6. Motor de grabación
- **Hilo escritor:** si el disco se atrasa, el codificador ya no se atrasa (menos cuadros perdidos y tirones).
- **Ajuste automático:** si el codificador se atrasa ~250 ms durante 3 s seguidos, baja el bitrate (hasta 45 %) y lo sube cuando se recupera. No baja los fps.
- **Modo juego:** prioridad más alta al servicio y al hilo de video; revisión de temperatura y notificación cada 15 s.
- Aviso de RAM baja antes de empezar a grabar.
- Registro de diagnóstico: solo eventos importantes, nunca por cuadro (~160 KB con rotación). Viaja en el informe de Soporte.

## 7. Los fps pedidos son los que se graban
- Antes, con 60 fps el video salía con menos: había un mínimo de 40 ms (25 fps), y 66 ms (15 fps) en gama baja, entre cuadros repetidos.
- Ahora, si no llega un cuadro nuevo en 1/fps segundos, se repite el anterior. Vale para todos los valores (30, 45, 60, 90, 120).
- Al guardar, el aviso muestra los **fps reales** del archivo.
- Una pantalla de 60 Hz no da más de 60 cuadros distintos: con 90 o 120 fps solo se rellena hasta los Hz de la pantalla.
- En gama baja puede gastar un poco más; si lo notas, baja los fps.

## 8. Idiomas y avisos de espacio
- **Idioma** (Ajustes → Idioma): Automático, Español, English, Português. Automático usa el idioma del teléfono; cualquier otro idioma → inglés. Los textos están en `assets/lang.txt`. Lo que escribe GitHub en las novedades no se traduce.
- **Antes de grabar:** si hay menos de 100 MB libres, avisa cuántos tienes.
- **Al iniciar:** si caben menos de 5 min a esa calidad, avisa cuántos minutos caben.
- **Durante la grabación:** aviso a ~5 min y a ~1 min de espacio restante.
- **Si se llena:** «Sin espacio (X MB libres): grabación guardada». Se detiene con 60 MB libres para dejar sitio al cierre y a la reparación.

## Lo que no se puede
- **Reducir la resolución interna del juego** sin cambiar el tamaño del video: requiere root, ADB o Shizuku. Lo equivalente es bajar resolución o fps (perfiles Ahorro / Ultraligero).
- **Cambiar resolución, fps o códec durante la grabación.** Se elige antes de empezar.
- **Garantizar que ningún video falle:** si un equipo tiene un codificador defectuoso puede haber otros casos; por eso está el informe de Soporte.

## Pruebas rápidas antes de publicar
1. **Notificaciones:** revoca el permiso (Android 13+) y toca *Conceder*: debe salir el aviso del sistema. Recházalo dos veces y toca de nuevo: debe abrir el interruptor de RecLite.
2. **Segundo plano:** toca *Activar*, acepta y comprueba que diga *Activado*.
3. **Prueba de rendimiento:** corre la prueba y mira el perfil en *Mis perfiles*.
4. **Soporte:** envía un informe con una foto y revisa que traiga *Estado de RecLite* y *Últimos eventos*.
5. **FPS:** graba a 60 fps con la pantalla quieta; el aviso al guardar debe decir cerca de 60 fps reales. Repite con 30.
6. **Idiomas:** cambia a English y Português.
7. **`targetSdk 33`:** graba, guarda en la galería, comparte, usa el botón de ajustes rápidos y la cuenta atrás sobre otras apps.

## Texto para el Release de GitHub
```
## Nuevo
- Botón para activar las notificaciones con un solo toque, sin pasar por Ajustes
- Botón «Activar» para ejecutar en segundo plano con un solo toque
- Prueba de rendimiento: crea un perfil personalizado para tu teléfono
- Soporte por correo: envía un informe con fotos o videos y los datos de tu teléfono
- Nuevo idioma: ahora puedes usar RecLite en inglés y portugués
- Avisos de espacio más claros antes y durante la grabación

## Mejoras
- Optimizado el motor de grabación: menos lag y menos cuadros perdidos
- Ajuste automático de calidad cuando el equipo va justo
- Copia de rescate para reparar videos dañados
- Se detecta cuando las notificaciones están apagadas en el sistema

## Correcciones
- Corregido que al elegir 60 fps (o cualquier otro valor) el video saliera con menos fps
- Corregido el video que no abría después de grabar
- Recupera grabaciones que quedaron a medias si Android cierra la app

## Cambios
- Se quitó la opción «Enviar informe de errores» (ahora está el soporte por correo)
```

---

# Cambios de la 2.8 (incluidos)
- Si el audio no arrancaba y detenías pronto, el video se borraba: ahora se guarda solo con video.
- Una pista de audio sin muestras hacía fallar el cierre: ahora se inserta un instante de silencio.
- Si la cola del audio se llenaba se tiraban cuadros: ahora arranca solo con video.
- Si el almacenamiento falla 40 veces seguidas, detiene y guarda lo grabado.
- Vigilante de 20 s para que el cierre no se cuelgue; mensajes de error claros.
- Servicio con tipo `mediaProjection` (Android 10–16) y permiso `FOREGROUND_SERVICE_MEDIA_PROJECTION`.
- Hilo de video con prioridad alta; cuadro clave cada 2 s en gama baja.
- Biblioteca más fluida: sin miniaturas mientras se graba, caché de 64, paginada de 20 en 20.
- Sin chequeo de actualizaciones mientras se graba; exportación a galería más segura; Gradle con `parallel` y `caching`.

---

## Extra — Anillo de espacio mejorado
- Los textos de la pantalla quedan **como antes**; solo cambió el círculo.
- **Colores según el espacio que queda:** verde (de sobra, 45 % o más), amarillo (medio), naranja (poco, menos de 25 %) y rojo (casi nada, menos de 10 %).
- En el **centro** dice cuánto queda en GB (ej. «11 GB» y debajo «quedan»); el número cuenta junto con el arco y termina en el valor real.
- La raya del arco es la de siempre (lisa, mismo grosor y puntas redondas); solo cambian los colores y el texto del centro.

---

## Extra — Animaciones más fluidas (sin rebote)
- Se quitaron todos los **rebotes** (Overshoot). Ahora todo entra y sale con curvas suaves (`Theme.OUT`, `Theme.IN`, `Theme.INOUT`): arranca rápido y frena despacio.
- Son solo 3 objetos compartidos para toda la app (casi 0 memoria extra). Siguen siendo solo escala/transparencia/desplazamiento, sin capas de hardware ni imágenes nuevas.
- Duraciones un poco más largas (+90 ms donde había rebote), el efecto de «pop» arranca en 78 % en vez de 50 % y el latido del chip/contador es más leve, para que no se vea brusco.
- Cambios de color, ancho, anillo, botón de grabar y fondo también usan la misma curva suave.

---

## Extra — Menos RAM (sin cambiar nada visual ni la grabación)
- **Editor de recorte:** las 12 miniaturas de la línea de tiempo se sacan ya reducidas (Android 8.1+), en vez de decodificar el cuadro completo (un cuadro 4K ocupa ~33 MB de golpe). Quita los picos de memoria más grandes de la app.
- **Biblioteca:** el cuadro grande original de cada miniatura se libera al instante, sin esperar al recolector de basura (Android 8.0 y menores).
- **Cuando el sistema va justo de memoria** (aunque la app se vea), la caché de miniaturas se recorta a la mitad; al irte de la app se vacía todo, incluida la caché de traducciones.
- No se tocó `Pipe.java` ni `RecorderService.java`.

---

## Extra — Bola flotante y Capturas
**Bola flotante** (`FloatService.java`)
- Burbuja redonda que se arrastra y se pega al borde. Al tocarla, 4 botones redondos salen **en arco** desde ella con una animación de entrada sencilla: **Pausa/Reanudar**, **Grabar** (rojo; si ya graba se vuelve **Detener**), **Captura** y **Quitar la bola** (X).
- La burbuja es **blanca** con un icono propio (`BallGlyph.java`): el teléfono del logo pero solo el trazo **negro**, sin el fondo morado, con una muesca y el punto rojo con halo; colores fijos que no cambian con el tema. Los iconos de los botones (pausa, captura, X) también son negros. Muestra el **tiempo grabado** (mm:ss, pequeño y con sombra) en rojo al grabar y en ámbar en pausa.
- **Grabar desde la bola no abre RecLite:** solo sale el aviso del sistema encima del juego (pantalla invisible `BallActivity`) y la grabación empieza. Si faltan permisos, ahí sí abre RecLite para pedirlos.
- **No sale en el video:** con «Ocultar la bola mientras grabo» (activado por defecto) la bola se esconde sola a los pocos segundos de empezar y queda una franja invisible en el borde; tocarla saca la bola un momento. Se acabó el cuadrado negro (ya no se usa `FLAG_SECURE`, que en muchos teléfonos lo dibuja).
- **Sin saltos al abrir/cerrar:** la bola va anclada al borde y centrada dentro de su ventana, así no se mueve de sitio mientras Android cambia el tamaño de la ventana (antes saltaba o se cortaba un instante).
- Se esconde sola mientras RecLite está abierto y reaparece con un fundido suave al salir. Notificación mínima con botón «Quitar».
- **La X (y «Quitar») solo quita la bola por ahora:** el ajuste de Ajustes → Bola flotante **no cambia** y la bola vuelve la próxima vez que abras RecLite.
- Iconos propios dibujados con Canvas, sin emoji ni imágenes. Solo anima escala, transparencia y desplazamiento.

**Capturas con motor propio** (`ShotEngine.java`, `ShotService.java`, `Shots.java`)
- Se quitó el servicio de accesibilidad. Ahora la captura usa `MediaProjection`: abre una pantalla virtual, toma **un** cuadro, lo guarda y lo suelta todo (nada queda vivo entre capturas).
- La bola se esconde del todo un instante antes de capturar para no salir en la imagen.
- **Mientras grabas** usa la misma proyección de la grabación. **Sin grabar**, pide el aviso del sistema la primera vez y reutiliza el permiso después (si Android lo invalida, lo vuelve a pedir una vez).
- Se guardan en RecLite y, si lo dejas activado, también en la **galería** (Pictures/GrabaPantalla).
- Biblioteca → pestaña **Capturas**: cuadrícula de 3 columnas con miniaturas ligeras. Tocar abre la imagen; mantener pulsado la borra (solo de RecLite).

**Tutorial:** nueva página «Bola flotante» (activarla y ocultarla en el video). Ahora son 6 pasos.

**Cambio mínimo en el motor de grabación:** `RecorderService.java` solo expone `RecorderService.shotProj` (la proyección en curso, solo lectura) para poder capturar mientras se graba. La grabación en sí no cambió. `Pipe.java` sigue idéntico al original.

**Archivos nuevos:** `FloatService`, `BallActivity`, `ShotEngine`, `ShotService`, `Shots`. Modificados: `MainActivity`, `IconView` (cámara, cerrar), `VideoProvider`, `RecorderService` (3 líneas), `AndroidManifest.xml`, `assets/lang.txt`.

## Ajuste final de la bola (color y animación)
- La bola en reposo ahora es negra (0xFF111216), a juego con el tema; el icono (teléfono) y los glifos de los botones son blancos para que se vean. Al grabar sigue en rojo y en pausa en ámbar.
- Quitada la animación de aparición (fundido y escala): al cerrar RecLite la bola aparece directamente, sin ningún efecto.

## Bola: color sólido del tema y salto al cerrar
- La bola (y los botones) usan el color sólido de las tarjetas del tema (Theme.SURF3, opaco, sin transparencia), con icono del color de texto del tema y un borde blanco sólido de 2 dp.
- Corregido el salto (sube y vuelve) al cerrar RecLite: antes la ventana de la bola se ocultaba con GONE y se volvía a medir al aparecer; ahora usa INVISIBLE, así la ventana conserva su posición y no se recalcula.

## Bola flotante: versión final de pulido
- Más pequeña: bola 46 dp (antes 56), botones 38 dp, icono y letras del contador más pequeños.
- Color como en la captura: bola del color primario del tema (lavanda) con el icono oscuro; botones del gris de las tarjetas; grabar en rojo. Borde fino (1 dp) del tono oscuro del tema.
- Sin notificación: el servicio de la bola ya no es de primer plano.
- Menú en ventana aparte: la bola ya no cambia de tamaño ni de posición al abrir/cerrar (se acabó el salto). El menú sale y entra con la misma animación a la inversa.
- Al grabar, a los 3 s sin tocarla la bola se guarda por la mitad en el borde deslizándose; al tocarla sale con la animación inversa y vuelve a guardarse a los 3 s.
- Corregido: tras quitar la bola con la X, al volver a abrir RecLite y salir, la bola vuelve a aparecer.

## Bola flotante: modos al grabar
- Color: otra vez el gris sólido del tema, con borde fino lavanda; grabar sigue en rojo.
- Recuperada la animación de entrada de la bola (crece y aparece) y los botones salen un instante después, ya con la ventana lista.
- Opción apagada (por defecto): a los 3 s sin tocarla la bola se guarda por la mitad en el borde con animación y se pone semitransparente; al tocarla sale entera.
- Opción «Ocultar la bola mientras grabo» encendida: como la original (se desvanece), pero deja una barrita blanca fina semitransparente en el borde; tocarla devuelve la bola.
- Mini tutorial «¿Cómo funciona al grabar?» en la tarjeta de la bola (Ajustes y tutorial), traducido en lang.txt.
