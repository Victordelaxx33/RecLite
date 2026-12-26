# Votos de RecLite en una hoja de Google

Los usuarios votan dentro de la app y cada voto se anota en tu hoja. Es gratis y solo tú ves la hoja.

## Preparar (una sola vez)

1. Entra en [sheets.google.com](https://sheets.google.com) y crea una hoja en blanco, por ejemplo «Votos RecLite».
2. Menú **Extensiones > Apps Script**.
3. Borra lo que aparece, pega el contenido de [`Codigo.gs`](Codigo.gs) y guarda.
4. **Implementar > Nueva implementación**, tipo **Aplicación web**.
5. **Ejecutar como:** Yo. **Quién tiene acceso:** Cualquier persona.
6. Pulsa **Implementar**, autoriza con tu cuenta y copia la URL que termina en `/exec`.

## Publicar una encuesta

En el [panel de anuncios](https://victordelaxx33.github.io/RecLite/anuncios.html): tipo **Encuesta**, en «¿Cómo te llega la respuesta?» elige **A tu hoja de Google**, pega la URL `/exec` y pon `3.2` en la versión mínima. Los APK anteriores no saben enviar a la hoja.

## Ver los votos

Abre tu hoja: la pestaña **Votos** tiene cada respuesta y **Resumen** las cuenta.

## Qué se envía

El id de la encuesta, la opción elegida, el comentario, la versión de la app y un código al azar de la instalación (para contar un voto por teléfono). No se envían nombres, correos ni números.

La URL `/exec` queda a la vista en `anuncios.json`, así que alguien con ganas podría enviar votos falsos. Sirve para opiniones, no para sorteos ni premios.
