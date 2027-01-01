# Auriora · guía de trabajo

- El código Android vive en `base/upstream`. No repitas el clonado ni sustituyas submódulos: el historial Kalarm/WakeNudge y KUI fijado son parte de la trazabilidad.
- Conserva la firma y `applicationId es.koalasan.auriora` de distribución, `.debug` solo en diagnóstico. No toques la instalación ni los datos originales de Kalarm.
- Antes de editar el motor de alarmas, lee `docs/ARQUITECTURA.md` y sus pruebas. Mantén la salida de emergencia, los límites Android y la restauración explícita de copias.
- Usa la identidad Material 3 verde/morado y verifica accesibilidad; no uses capturas inventadas ni material de marca de otro producto.
- Ejecuta `python3 tools/validate_auriora.py`, `python3 tools/test_prepare_release.py` y las tareas Gradle apropiadas. Registra evidencia, incertidumbres y fallos; el usuario verifica el dispositivo físico.
- No publiques releases, almacenes secretos o modifiques servicios externos sin autorización. Mantén el actualizador y los informes limitados a `KoalaSan/Auriora`.
- Respeta [LICENSE](LICENSE), [NOTICE](NOTICE) y [proveniencia](docs/BASE.md). No reescribas el historial atribuido para borrar código anterior.
