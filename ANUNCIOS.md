# Anuncios de RecLite

La app lee `anuncios.json` de este repositorio. Cuando hay un anuncio nuevo, sale al abrir RecLite
y también queda en el botón del megáfono.

## Primera vez
1. Sube a GitHub `anuncios.json` y `anuncios.html` (en la raíz del repositorio, rama `main`).
2. Compila la app, sube el número de versión y publica el APK como siempre
   (ver COMO_PUBLICAR_VERSION.md). Las versiones anteriores no muestran anuncios.

## Publicar un anuncio
1. Abre `anuncios.html`.
2. En **Anuncios**, elige una plantilla o edita uno. En **Editor**, pulsa **Guardar en la lista**.
3. En **Publicar**:
   - Directo: pega un token «fine-grained» de GitHub, limitado a este repositorio, con
     *Contents: Read and write* y fecha de caducidad. No marques «recordar» en equipos ajenos.
   - A mano: **Copiar**, **Abrir en GitHub**, pegar y **Commit changes**.

Para quitar todo de la app: **Pausar todos** y publica.

GitHub puede tardar unos minutos en servir el cambio, y la app revisa como mucho cada 10 minutos
(al abrir el botón del megáfono revisa en el momento).

El campo **Video** muestra la miniatura de YouTube (las versiones antiguas de la app no lo muestran).
En **Votos** puedes pegar los correos de una encuesta y ver el recuento.

## Encuestas
La app no tiene servidor, así que no cuenta votos sola. La respuesta te llega por correo
(el usuario pulsa enviar) o a un formulario que tú pongas. Con Google Forms: crea un enlace
prerrellenado y cambia el valor de ejemplo por `{voto}`.

## Cierre
El tipo "cierre" avisa que la app cierra. Si desmarcas "El usuario puede omitirlo",
la ventana no se puede saltar: úsalo solo si de verdad quieres bloquear la app.

## Personalizar el aspecto
En **Diseño**: diseños listos, «Sorpréndeme», dibujo de la cabecera, forma del ícono, marcas de la lista y estilo de botones.
En **Texto**: «Nota destacada» y «Firma» (se pueden traducir).
El aspecto nuevo solo se ve en la app compilada con estos cambios; las versiones anteriores ignoran los campos nuevos.
La fuente del panel se carga de Google Fonts; sin conexión usa la del teléfono.
