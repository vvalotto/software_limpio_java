# 0009. Límites de DesignReviewer para Java

- **Fecha:** 2026-12-26
- **Estado:** Aceptada. Completa la medición que pedía la [0003](0003-bloqueo-despues-de-calibrar.md)

## Contexto

Con los límites de la versión Python, más de un tercio de los archivos de proyectos conocidos tenía algún hallazgo crítico. Se midieron tres proyectos abiertos, sin SpotBugs:

| Proyecto | Archivos | Con críticos, límites de Python | Con críticos, límites nuevos |
| --- | --- | --- | --- |
| Spring PetClinic | 30 | 17 % | 0 % |
| `maven-core` 3.9.11 | 363 | 38 % | 13 % |
| Motores de JUnit 6.1.3 (`junit-platform-engine` y `junit-jupiter-engine`) | 234 | 39 % | 15 % |

## Decisión

| Límite | Python | Java |
| --- | --- | --- |
| `max_cbo` | 5, con todas las clases ajenas | 10, solo con clases del proyecto |
| `max_wmc` | 20 | 50 |
| `max_god_object_lines` | 300 | 500 |
| `max_method_lines` | 20 | 30 |
| `max_fan_out` | 7 módulos | 10 paquetes |

Los demás no cambian. Además, al revisar una muestra de los hallazgos se corrigieron tres falsos resultados:

- `circular_dependencies` no marca una interfaz que crea sus propias implementaciones, como `List.of`.
- `law_of_demeter` no marca los builders a los que se llega desde otro objeto.
- `module-info.java` no se analiza. PMD no entiende `requires static transitive` y el análisis quedaba incompleto.

## Consecuencias

- Los críticos que quedan en `maven-core` y JUnit son clases grandes, muy acopladas o que dependen una de la otra. Un proyecto heredado los puede aceptar con la línea de base.
- Los límites salen de proyectos de infraestructura y de un ejemplo de Spring. Falta comprobarlos con una aplicación de negocio.
- SpotBugs no se midió, porque necesita los proyectos compilados.
- El proyecto de ejemplo conserva los límites de Python en su configuración, para mostrar cada defecto con una clase corta.
