# Estado y próximos pasos

- Base independiente, rediseño inicial, actualizador y reportes voluntarios: implementados en código.
- CI: el primer build de la fuente compiló y ejecutó 1169 pruebas; cuatro fallaron por identidad de copia, test del agente de actualización, texto de privacidad y cambio del estado inicial de color dinámico. Se corrigieron esas regresiones; una nueva ejecución debe confirmar el resultado.
- APK: no declarar una entrega válida hasta que CI produzca un artefacto comprobado. El usuario verifica el funcionamiento físico, en especial alarma exacta, permisos, pantalla bloqueada, reinicio, misión, posponer y salida de emergencia.
- Firma: preparar artefacto firmado con una clave persistente autorizada; revisar y aprobar su publicación en Releases por separado. Mantener el mismo paquete y firma en las actualizaciones.
- Próximas mejoras: localización completa, accesibilidad, pruebas de widgets y pruebas manuales de migración de copias. No se propone Home Assistant, servicios externos ni tiendas en esta fase.
