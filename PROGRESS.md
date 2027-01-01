# Registro de validación de Auriora

- Fuente inicial Kalarm: `e6f419063d524650dbeef3bcc84535b639ad5f5e`; adaptación `4a34a34d2c6bd7bf1f9b80be148bfea92e4e82b9`. Se conserva el historial Apache-2.0 y el submódulo KUI `d704ade50b32d560709ef09f2b1115e227b86217`.
- CI [53129965720](https://github.com/KoalaSan/Auriora/actions/runs/53129965720): falló por paquete obsoleto `tools` del instalador Android anterior; corregido con sdkmanager del runner.
- CI [53130458963](https://github.com/KoalaSan/Auriora/actions/runs/53130458963): compilación Kotlin llegó a las pruebas automatizadas; 1169 tests ejecutados, cuatro fallos enumerados en [estado](docs/ROADMAP.md). No se produjo un artefacto verificable.
- Se aplicaron correcciones directas al código/test según el fallo observado y se mantiene CI. El próximo resultado determinará si existe APK debug comprobada.
- Pendiente: firma persistente autorizada, validación física y aprobación de release. No hay claves en este repositorio y no se afirma una publicación ni una prueba física.
