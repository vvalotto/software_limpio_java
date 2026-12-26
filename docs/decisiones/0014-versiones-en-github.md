# 0014. Las versiones se publican en GitHub

- **Fecha:** 2026-12-26
- **Estado:** Aceptada

## Contexto

Hasta ahora, para usar los agentes había que compilar este repositorio. Maven Central necesita una cuenta, un espacio de nombres verificado y una clave de firma, y lo que se publica ahí no se puede borrar.

## Decisión

- Cada versión se publica en GitHub con los tres JAR ejecutables y sus sumas SHA-256.
- La publicación se inicia a mano desde Actions, solo sobre `main`. Compila y prueba todo antes de publicar.
- El `pom.xml` queda siempre en `SNAPSHOT`: el número se fija al publicar. Así publicar no requiere un commit.
- Cada JAR lleva las licencias y los avisos de copyright de las bibliotecas que incluye, algunas LGPL y MPL. La lista se genera al compilar, y la compilación falla si una biblioteca no declara licencia.

Maven Central y un plugin de Maven quedan para después.

## Consecuencias

- Alcanza con tener Java 21 para usar los agentes.
- No hay actualización automática: cada proyecto elige cuándo cambiar de versión.
- Los avisos de las bibliotecas BSD y MIT están en `licenses/AVISOS.txt` y se mantienen a mano: hay que revisarlos al agregar una biblioteca.
