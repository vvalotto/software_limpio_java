# 0002. Reutilizar herramientas y escribir solo lo que falta

- **Fecha:** 2026-12-26
- **Estado:** Aceptada

## Contexto

PMD, Checkstyle, SpotBugs y ArchUnit ya resuelven buena parte de las verificaciones.

## Decisión

Usar esas herramientas detrás de interfaces del núcleo. Las reglas propias sobre código fuente se escriben como reglas de PMD, para no sumar otro parser.

## Consecuencias

- El núcleo no depende de ninguna herramienta de análisis.
- Las reglas propias quedan atadas a la versión de PMD, que se fija y se actualiza en un pull request aparte.
