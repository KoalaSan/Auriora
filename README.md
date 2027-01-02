# Auriora

[![CI Android](https://github.com/KoalaSan/Auriora/actions/workflows/android.yml/badge.svg)](https://github.com/KoalaSan/Auriora/actions/workflows/android.yml) · [Apache-2.0](LICENSE)

Reloj, alarmas con misiones, reloj mundial, temporizadores y cronómetro para Android. Auriora es independiente de Kalarm (`es.koalasan.auriora`), conserva su motor WakeNudge y adopta una identidad Material 3 verde y morada. No sustituye ni elimina la instalación o los datos de Kalarm. El diseño de Brutus sirvió como referencia funcional y visual; no se ha copiado su marca ni código.

## Estado inicial

- Alarmas repetibles, sonido y vibración, repetición, misiones (matemáticas, QR, movimiento y otras), diagnósticos y widgets ya implementados en el motor heredado.
- Paletas fijas de la suite, temas claro, oscuro y AMOLED, Material You opcional, formas expresivas y un icono adaptativo propio.
- Panel propio de actualizaciones desde Ajustes y Acerca de: versión instalada, novedades de GitHub, comprobación automática opcional, progreso real por bytes, cancelación y reintento, verificación del APK por tamaño, SHA-256, paquete, versión y firma. Android solicita confirmación para instalar. No se inicia una actualización durante una alarma activa.
- Informes opcionales desde Acerca de, con vista previa y borrador de incidencia del repositorio GitHub. No se publican automáticamente ni se abre el formulario mientras hay una alarma activa.
- Primera localización española: navegación, pantallas principales, apariencia y actualización; las cadenas no traducidas usan inglés.
- Importación explícita de archivos de copia de seguridad de Kalarm y WakeNudge, conservando el formato y sin borrar archivos de origen. Se recomienda probar una alarma antes de confiar en la instalación.

La versión estable publicada es 1.0.1 (código 2); la candidata 1.0.2 (código 3) incorpora el nuevo panel de Ajustes y Actualizaciones. Consulta [Releases](https://github.com/KoalaSan/Auriora/releases) para las versiones publicadas y las [ejecuciones de CI](https://github.com/KoalaSan/Auriora/actions/workflows/android.yml) para las verificaciones. La publicación y la prueba física de la candidata están pendientes.

## Compilar

```sh
git submodule update --init --recursive
cd base/upstream
bash gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

JDK 17 o compatible, Gradle 9.8.2 (wrapper), Android SDK API 37. Las pruebas manuales y los permisos de alarma se comprueban en el teléfono del usuario; no se afirma validación en dispositivo físico. El debug tiene el sufijo `.debug`, distinto de la distribución firmada.

## Documentación

- [Desarrollo y estructura](docs/DEVELOPMENT.md)
- [Diseño e identidad](docs/DESIGN_SYSTEM.md)
- [Arquitectura de alarmas](docs/ARQUITECTURA.md)
- [Pruebas y estado del proyecto](docs/TESTS.md) · [validación](PROGRESS.md)
- [Firma, artefactos y publicación](docs/RELEASE.md)

## Publicación y actualización

El repositorio de distribución es [KoalaSan/Auriora](https://github.com/KoalaSan/Auriora). Para distribuir una actualización se necesita una release estable `vMAJOR.MINOR.PATCH`, un APK con `applicationId es.koalasan.auriora` y `versionCode` mayor que el instalado, y `update.json` con `packageName`, `versionCode`, `versionName`, `apkName` y `sha256`. El APK se firma con una clave propia y **la misma firma** en todas las entregas. La utilidad `python3 tools/prepare_release.py --help` verifica la firma, el paquete, la versión y genera `update.json` sin subir nada. Nunca incorporar las claves privadas al repositorio. El flujo manual **Preparar artefactos firmados de Auriora** ensambla y verifica los archivos con una clave persistente del entorno `auriora-signing`, sin publicarlos. Sus secretos deben configurarse por el propietario; si faltan, se detiene. Antes de publicar verificar la firma y las propiedades del APK, emitir sus sumas y probar en Android. La red se reserva para consultar GitHub y descargar las actualizaciones elegidas por el usuario.

## Atribuciones

Adaptado y mantenido por Nicolás Rivas (@KoalaSan). Se conservan las atribuciones y licencias originales.

- Basado en [KoalaSan/Kalarm](https://github.com/KoalaSan/Kalarm) commit `e6f419063d524650dbeef3bcc84535b639ad5f5e`, que deriva de [riyadmondol2006/WakeNudge](https://github.com/riyadmondol2006/WakeNudge), Apache-2.0. Se conservan [LICENSE](base/upstream/LICENSE), [NOTICE](base/upstream/NOTICE), copyrights e historial upstream. Los nombres internos de paquetes se conservan para no modificar arbitrariamente la arquitectura.
- [Brutus](https://github.com/pepperonas/brutus) commit `3e50dd784be0d6b84b212cc5a52fa2ec55b84897`, MIT, referencia visual/funcional. No se incluyeron sus recursos ni código.
- Sistema común Material 3 de [KoalaSan/KUI](https://github.com/KoalaSan/KUI). El adaptador original está fijado al submódulo; la paleta semántica y el actualizador común se incorporan al código de Auriora.

Política de privacidad: [PRIVACY.md](PRIVACY.md). No se distribuye en ninguna tienda externa sin autorización.

El historial público atribuido de Kalarm se conserva como ascendencia. La carpeta de artefactos antiguos ya no forma parte del árbol de desarrollo de Auriora; nunca se redistribuye una APK anterior como si fuera Auriora. Los informes de la app abren borradores de incidencias solo en este repositorio.
