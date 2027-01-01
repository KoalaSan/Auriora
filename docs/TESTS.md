# Validación

Ejecutar en raíz `python3 tools/validate_auriora.py` y `python3 tools/test_prepare_release.py`. Esta segunda prueba simula salidas de SDK para comprobar rechazo de paquete/firma/versión incorrectos; no prueba un APK real. Desde `base/upstream`, ejecutar `bash gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` y revisar cada resultado. GitHub CI usa el mismo proyecto y la plataforma Android fijada. Necesita éxito en todas las tareas para considerar válido el APK debug. Los metadatos de tienda se mantienen como texto de desarrollo; las restricciones de dimensiones de capturas se aplican si se aportan gráficos aprobados.

Pruebas del motor: recurrencia, huecos/duplicados DST, zonas, fechas excepcionales, snooze, colisiones PendingIntent, restauración, migración, misiones, audio y revocación de permisos. No eliminar una prueba por fallar; corregir la causa y comprobar de nuevo.

El usuario realiza las pruebas físicas: instalar/actualizar, alarma en pantalla bloqueada, permisos, batería, reinicio antes/después desbloqueo, silencio/DND, Bluetooth, QR sin cámara, emergencia, widgets, temas, almacenamiento y copia previa. Utiliza una alarma secundaria de respaldo. La prueba CI no demuestra funcionamiento en un teléfono físico ni compatibilidad de una firma distinta.
