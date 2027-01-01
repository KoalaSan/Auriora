# Preparar una versión de Auriora

La distribución de Auriora corresponde exclusivamente a [KoalaSan/Auriora](https://github.com/KoalaSan/Auriora). No se publica automáticamente desde `main`. El flujo de CI compila y valida la APK debug (`es.koalasan.auriora.debug`). Esa APK es para pruebas, no es la instalación estable ni puede ser actualizada con un paquete de firma diferente. No se debe instalar o publicar una release sin comprobar la firma, el paquete y el código de versión.

## Firma persistente, independiente por aplicación

Auriora usa `es.koalasan.auriora` para distribución y una **clave de release autorizada y persistente propia**. Conserva una copia segura offline, no reemplaces la clave cuando se prepare otra versión y no uses la clave de Kalarm, la de otro proyecto ni la clave debug. Este repositorio no genera, guarda ni muestra secretos. Configurarlos corresponde al propietario del proyecto. En GitHub Settings → Environments crea `auriora-signing` con acceso restringido a `main` y, si está disponible, aprobación del propietario. Dentro de ese entorno configura:

| Secreto / variable | Uso |
|---|---|
| `AURIORA_KEYSTORE_B64` (secreto) | Keystore de la clave autorizada codificado en base64, una única línea |
| `AURIORA_KEYSTORE_PASSWORD` (secreto) | Contraseña del almacén |
| `AURIORA_KEY_ALIAS` (secreto) | Alias de la clave Auriora |
| `AURIORA_KEY_PASSWORD` (secreto) | Contraseña de la clave |
| `AURIORA_SIGNING_CERT_SHA256` (variable) | Huella pública SHA-256 previamente verificada del certificado autorizado |

No pegues valores en issues, logs, cambios del código ni mensajes. La huella pública no es la clave privada; fija el certificado esperado para todas las versiones. Una sustitución de la firma rompe la compatibilidad de actualización directa; consulta al propietario antes de cualquier migración. No se inventan secretos ni se realiza una firma de producción cuando no existen.

## Preparación manual, revisión y publicación separadas

1. Verifica una ejecución de CI correcta y prueba la APK debug en un dispositivo de respaldo; revisa los fallos y permisos. Para alarmas asegúrate de comprobar reinicio, pantalla bloqueada, misión y salida de emergencia. La CI no sustituye la prueba física.
2. En Actions → **Preparar artefactos firmados de Auriora**, el propietario puede iniciar una ejecución manual sobre `main` con nombre estable (`0.1.12`, por ejemplo), código Android numérico creciente y el código de la última release (0 si no existe ninguna). El workflow comprueba esos valores contra la última release estable, ejecuta las pruebas, firma usando la clave autorizada, valida el APK y genera el manifiesto. No hay permisos para publicar releases. Si los secretos o la huella no están configurados, falla en vez de firmar con credenciales distintas o publicar una APK debug.
3. Descarga el artefacto `Auriora-signed-candidate-VERSION`. Contiene `Auriora-VERSION.apk`, `update.json` y `SHA256SUMS.txt`. Verifica SHA-256, identidad y certificado; no distribuyas APK que no supere la verificación. La herramienta local `tools/prepare_release.py --help` verifica la firma, paquete, versión y genera `update.json` sin subir nada. Conserva la trazabilidad del commit y la CI.
4. Solo con aprobación específica del propietario, crea un borrador de release en GitHub con tag `vVERSION`, incluye los tres archivos y notas exactas; publica únicamente cuando estén comprobados y disponibles. Antes de publicar, verifica de nuevo que `versionCode` es mayor que el de la última release y que el certificado es el mismo. No usar prerelease para alimentar el actualizador estable ni eliminar una versión utilizada por alguien.

## Manifiesto de actualización

`update.json` incluye `packageName`, `versionCode`, `versionName`, `apkName` y `sha256`. La app rechaza APK que no coincide en paquete, firma, tamaño, hash y versión. No descarga automáticamente: la persona elige y confirma en Android. Nunca se inicia una actualización durante una alarma activa. Un repositorio sin release compatible se considera sin actualización disponible.

## Publicación fuera de GitHub

No se ha autorizado una publicación en tiendas. Solo se conservará texto de desarrollo; las capturas auténticas de una versión de Auriora deberán comprobarse antes de incorporarlas. No usar logo, capturas ni APK de Kalarm/WakeNudge como si fueran de Auriora.
