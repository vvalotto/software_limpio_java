# 0015. El plugin de Maven ejecuta los agentes una vez por proyecto

- **Fecha:** 2026-12-26
- **Estado:** Aceptada

## Contexto

Descargar los JAR a mano obliga a cada integrante del equipo, y a la integración continua, a tener la misma versión. Con un plugin la versión queda escrita en el `pom.xml` y Maven lo descarga.

## Decisión

- Hay un objetivo por agente: `softwarelimpio:codeguard`, `softwarelimpio:designreviewer` y `softwarelimpio:architectanalyst`. Ejecutan los mismos comandos que los JAR, con la misma configuración, las mismas líneas de base y el mismo historial.
- Cada objetivo corre una sola vez sobre la carpeta donde se llamó a Maven, con todos sus módulos. Los agentes comparan clases y paquetes entre sí, así que revisar cada módulo por separado perdería hallazgos.
- Se usan después de compilar: `mvn verify softwarelimpio:designreviewer`. En un proyecto con varios módulos no se pueden atar a una fase, porque Maven los ejecutaría antes de compilar el resto. El plugin lo rechaza y explica cómo hacerlo.
- Maven falla en los mismos casos en que el comando termina con un código distinto de 0.

## Consecuencias

- El hook de pre-commit sigue usando `codeguard.jar`: iniciar Maven en cada commit sería más lento.
- Hasta que el plugin esté en Maven Central, para usarlo hay que compilar este repositorio con `./mvnw install`.
- Las pruebas de `maven-plugin/src/it` ejecutan Maven sobre cuatro proyectos y agregan unos segundos a la compilación.
