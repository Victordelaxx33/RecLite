# Tutorial: repositorio, releases y versiones de RecLite

La app lee los **Releases** de GitHub (`Updater.REPO`, hoy `Victordelaxx33/RecLite`) para avisar de versiones nuevas
y para descargarlas desde dentro de la app.

## 1. Crear el repositorio (una sola vez)
1. Entra a **github.com** e inicia sesión (en el celular: menú del navegador → *Sitio de escritorio* si te cuesta).
2. Toca **+** (arriba) → **New repository**.
3. **Repository name:** `RecLite` (tiene que coincidir con `REPO` en `Updater.java`; si usas otro nombre, cámbialo ahí).
4. Márcalo **Public**. Si es privado, la app no puede leerlo.
5. Toca **Create repository**.

## 2. Subir los archivos (opcional)
No hace falta subir el código para que funcionen las versiones; solo los Releases. Si quieres guardarlo:
**Add file → Upload files** → selecciona los archivos/carpetas → **Commit changes**.

## 3. Sacar una versión nueva
1. En `app/build.gradle` sube `versionName` (ej. `"3.0"`) y `versionCode` (+1). Compila el **APK**.
2. En el repositorio: **Releases** (columna derecha, o pestaña *Code*) → **Create a new release**
   (o *Draft a new release*).
3. **Choose a tag** → escribe `v3.0` → **Create new tag: v3.0 on publish**.
4. **Release title:** `RecLite 3.0`.
5. **Description:** los cambios (ver formato abajo).
6. En **Attach binaries** (o *Attach files by dropping them here*) sube tu `.apk`. El nombre debe terminar en `.apk`.
7. Deja **sin marcar** *pre-release* y *draft* (la app los ignora).
8. Toca **Publish release**.

## 4. Reglas de las etiquetas (tags)
- Formato: `v` + número: `v3.0`, `v3.1`, `v3.2`. Siempre **mayor** que la anterior.
- Debe coincidir con el `versionName` de la app (`3.0` ↔ `v3.0`).
- **Tiene que llevar números.** Una etiqueta como `Leo` no sirve para comparar versiones.
- Para corregir un release: edítalo (lápiz) o bórralo y créalo otra vez; no reutilices una etiqueta con otro APK.

## 5. Cómo escribir la descripción
Títulos con `##` y un cambio por línea con `- `. La app pone un icono a cada línea:
estrella = nuevo (*Nuevo, Agregado, Añadido…*), rayo = mejora (*Mejora, Optimizado, Más rápido…*), check = corrección.

```
## Nuevo
- Nuevo aviso de actualización con todo lo que cambió
- Agregado el botón Más tarde

## Mejoras
- Optimizado el consumo en gama baja
- Más fluido el video a 60 fps

## Correcciones
- Corregido el audio retrasado
```

## 6. Qué verán los usuarios
- Al abrir la app, si hay una versión mayor que la instalada, sale el aviso **Nuevo parche** (se puede cerrar con
  *Más tarde*, pero vuelve a salir cada vez que abren la app hasta que actualicen).
- Al tocar **Descargar ahora** se abre el **menú de descarga** dentro de la app: porcentaje, barra de progreso animada,
  MB, velocidad, tiempo restante y los pasos *Descargar → Verificar → Instalar*. Al terminar verifica que el APK sea de
  RecLite y más nuevo, y abre el instalador de Android solo. La persona solo toca **Instalar** (Android siempre pide esa
  confirmación; no se puede saltar sin root).
- La primera vez Android pide el permiso **Permitir desde esta fuente** (instalar apps desconocidas) para RecLite. El menú
  lo explica con un botón *Dar permiso*; al volver a la app la instalación sigue sola.
- Si se corta internet o falta espacio: el menú muestra el motivo con **Reintentar** y **Abrir en el navegador**.
- Si ya bajaron la actualización y no la instalaron, el aviso dice **Instalar ahora** (no la baja otra vez).
- En **Novedades** (botón del periódico) se ven los cambios de la versión más reciente. **Todas las versiones** abre el
  historial: las versiones nuevas se bajan e instalan dentro de la app; las iguales o anteriores abren el navegador
  (Android no deja instalar una versión más vieja encima de otra).
- Si un release no tiene `.apk` adjunto, el botón abre la página del release en GitHub.

## 7. Soporte por correo
**Ajustes → Soporte** abre un mini informe: tipo de problema, descripción, qué hacía, cada cuánto pasa y contacto
(opcional). Se adjuntan solos el modelo del teléfono, Android, RAM, almacenamiento, pantalla, ajustes de RecLite,
permisos y lo que el equipo puede grabar. Se abre la app de correo con todo escrito para `victordelaxx33@gmail.com`
(el correo está en `Report.MAIL`, en `Report.java`). La persona ve el correo completo antes de enviarlo.
También puede adjuntar hasta 4 fotos o videos (se mandan como adjuntos con el selector de correo; Gmail acepta hasta 25 MB en total).

## 8. Problemas comunes
- **No sale el aviso:** revisa que el repositorio sea público, que el release no sea borrador/pre-release y que la
  etiqueta tenga un número mayor que el de la app instalada. La app guarda la consulta 6 horas; el botón
  *Buscar de nuevo* en Novedades la fuerza.
- **El botón abre GitHub y no descarga:** falta adjuntar el `.apk` al release.
- **"App no instalada" / "paquete en conflicto":** el APK debe estar firmado con la **misma clave** que el instalado y su
  `versionCode` debe ser mayor. Compila siempre con la misma firma (si un APK sale de AIDE y otro de Gradle/CodeAssist,
  las claves de depuración son distintas y Android no deja actualizar encima).
- **"El archivo no es más nuevo":** la app compara el `versionCode` del APK con el instalado; súbelo siempre (+1 como mínimo).
- **Probar antes de publicar:** la app ignora los borradores y los pre-release. Para probar el instalador interno,
  publica un release de prueba (por ejemplo `v3.1`) con un APK de `versionCode` mayor y bórralo al terminar.
- **Las personas con versiones anteriores a 2.8** bajan la 2.8 todavía por el navegador (su app vieja no trae el instalador
  interno). Desde la 2.8 en adelante todo es dentro de la app.
