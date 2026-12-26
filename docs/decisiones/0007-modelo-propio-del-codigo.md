# 0007. DesignReviewer trabaja sobre un modelo propio del código

- **Fecha:** 2026-12-26
- **Estado:** Aceptada. Ajusta la [0002](0002-reutilizar-herramientas.md)

## Contexto

La decisión 0002 preveía escribir cada regla propia como una regla de PMD. Pero PMD revisa un archivo por vez, y varias verificaciones de diseño comparan clases de archivos distintos: por ejemplo, saber si un método anula algo que funcionaba en la clase base.

## Decisión

PMD lee el código una vez y un solo paquete, `source`, lo convierte en un modelo de tipos, métodos y relaciones. Las verificaciones trabajan sobre ese modelo.

## Consecuencias

- Solo el paquete `source` conoce PMD.
- No hace falta compilar el proyecto analizado para las verificaciones que usan el modelo.
- Sin compilar, de una clase del mismo paquete solo se conoce el nombre simple. El modelo la busca primero en ese paquete.
- Un análisis incompleto termina con código 3, distinto del que se usará para bloquear.
