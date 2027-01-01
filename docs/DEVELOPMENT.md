# Desarrollo de Auriora

## Inicio rápido

```sh
git clone --recurse-submodules https://github.com/KoalaSan/Auriora.git
cd Auriora
python3 tools/validate_auriora.py
python3 tools/test_prepare_release.py
cd base/upstream
bash gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

JDK 17, Gradle wrapper 9.8.2, Android SDK Platform 37.0. Si ya existe un checkout, `git submodule update --init --recursive` recupera únicamente la dependencia fijada. No ejecutes antiguos scripts de preparación de Kalarm: la fuente ya está incluida. El flujo CI solo ejecuta validación y ofrece artefactos de diagnóstico; no publica Releases automáticamente.

## Organización

- `base/upstream/app/src/main`: código, recursos Android y almacenamiento de Auriora sobre el motor heredado.
- `base/upstream/app/src/test` y `androidTest`: pruebas originales y de la adaptación.
- `base/upstream/third_party/kui`: dependencia fuente fijada; no cambiar su commit sin validación.
- `tools`: validación de identidad, locales y seguridad de actualización; generación del manifiesto de actualización para un APK firmado.
- `.github/workflows`: CI propia. La preparación de un artefacto firmado requiere un disparo manual y clave persistente autorizada; no se publica desde CI.

No se incluyen antiguas APKs, capturas de tienda, logos de otro producto o bocetos obsoletos. Los recursos de la **app** siguen dentro del proyecto Android. Para cambios de UI conserva el soporte táctil, accesibilidad y temas; determina qué pantalla cambias a partir del código que renderiza el usuario. Referencia: [diseño](DESIGN_SYSTEM.md).

## Contribución y pruebas

Abre una incidencia voluntaria desde Acerca de o desde el repositorio. Reproduce el problema, añade o actualiza una prueba dirigida y revisa los resultados de CI. No compartas etiquetas de alarmas, grabaciones, logs privados ni credenciales. Para cambios de alarmas valida programación exacta, zona/DST, protección de misión, reinicio y permisos; prueba con una alarma secundaria de respaldo. Antes de distribución, consulta [pruebas](TESTS.md), [seguridad](../SECURITY.md) y [release](RELEASE.md).
