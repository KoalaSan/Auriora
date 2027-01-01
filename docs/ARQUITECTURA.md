# Arquitectura y límites de Auriora

Auriora es una aplicación Android independiente. Mantiene el motor Kalarm/WakeNudge (namespace interno `com.riyadm.wakenudge`), Jetpack Compose, Room, Hilt y el submódulo KUI fijado. El nombre de la instalación es `es.koalasan.auriora`; los datos de Kalarm no se consultan ni modifican. Las copias compatibles se importan únicamente a petición del usuario.

Las capas separan el dominio de alarmas y horarios, persistencia, scheduler Android, servicio de sonido, misiones, UI y widgets. Mantén identidades de ocurrencia y operaciones idempotentes, reconciliación al reiniciar, cambiar zona/hora y permisos. Usa la programación exacta que Android permite y respeta los límites de Doze, DND, force-stop y apagado. El servicio foreground y la salida de emergencia son esenciales; no prometas que una alarma pueda superar condiciones fuera de su control. La infraestructura upstream se describe con más detalle en [architecture](../base/upstream/docs/ARCHITECTURE.md).

La red se limita a las actualizaciones opcionales de `KoalaSan/Auriora`; la descarga se verifica antes de solicitar instalación y evita alarmas activas. Los informes de problemas solo generan un texto local, con resumen técnico opcional y vista previa antes de abrir un borrador de GitHub. No hay publicación automática ni credenciales de GitHub embebidas.
