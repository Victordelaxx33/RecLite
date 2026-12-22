# Anuncios de RecLite

La app lee `anuncios.json` de este repositorio. Cuando hay un anuncio nuevo, sale al abrir RecLite
y también queda en el botón del megáfono.

## Primera vez
1. Sube a GitHub `anuncios.json` y `anuncios.html` (en la raíz del repositorio, rama `main`).
2. Compila la app, sube el número de versión y publica el APK como siempre
   (ver COMO_PUBLICAR_VERSION.md). Las versiones anteriores no muestran anuncios.

## Publicar un anuncio
1. Abre `anuncios.html` (con GitHub Pages: https://victordelaxx33.github.io/RecLite/anuncios.html,
   o descargado, en el navegador).
2. Llena el formulario, mira la vista previa y pulsa **Guardar en la lista**.
3. Pulsa **Copiar**, luego **Abrir en GitHub**, borra todo, pega y **Commit changes**.

GitHub puede tardar unos minutos en servir el cambio, y la app revisa como mucho cada 10 minutos
(al abrir el botón del megáfono revisa en el momento).

## Encuestas
La app no tiene servidor, así que no cuenta votos sola. La respuesta te llega por correo
(el usuario pulsa enviar) o a un formulario que tú pongas. Con Google Forms: crea un enlace
prerrellenado y cambia el valor de ejemplo por `{voto}`.

## Cierre
El tipo "cierre" avisa que la app cierra. Si desmarcas "El usuario puede omitirlo",
la ventana no se puede saltar: úsalo solo si de verdad quieres bloquear la app.
