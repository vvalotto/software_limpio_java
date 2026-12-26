# 0001. Java 21 y Maven

- **Fecha:** 2026-12-26
- **Estado:** Aceptada

## Contexto

La versión original está escrita en Python. Las reglas propias para Java se apoyan en PMD y ArchUnit, que son bibliotecas Java.

## Decisión

Implementar los agentes en Java 21 y construirlos con Maven, usando Maven Wrapper.

## Consecuencias

- Quien use la herramienta solo necesita Java.
- El núcleo se reescribe: no se reutiliza código de Python.
- Java 21 es el mínimo para ejecutar; el código analizado puede usar otra versión.
