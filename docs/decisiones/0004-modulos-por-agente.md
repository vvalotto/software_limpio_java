# 0004. Un módulo Maven por agente

- **Fecha:** 2026-12-26
- **Estado:** Aceptada

## Contexto

Los tres agentes se usan en momentos distintos y tienen dependencias distintas.

## Decisión

Separar `core`, `codeguard`, `designreviewer` y `architectanalyst`. Los agentes dependen de `core` y nunca entre sí. Los adaptadores de herramientas se agregan cuando se incorpore la primera.

## Consecuencias

- Maven impide las dependencias no declaradas entre agentes.
- El identificador de grupo es `io.github.vvalotto.softwarelimpio`, apto para publicar en Maven Central.
