# 0011. ArchitectAnalyst mide paquetes con ArchUnit como lector

- **Fecha:** 2026-12-26
- **Estado:** Aceptada. Ajusta la [0002](0002-reutilizar-herramientas.md)

## Contexto

La versión Python mide módulos y agrupa por profundidad de carpeta. En Java la unidad natural es el paquete. ArchUnit lee las clases compiladas y ya trae métricas y búsqueda de ciclos, pero sus métricas de abstracción cuentan solo las clases públicas y su búsqueda de ciclos informa cada recorrido por separado: un grupo de 26 paquetes, como el de maven-core, daría una lista enorme.

## Decisión

- ArchUnit solo lee las clases y sus dependencias. Solo el paquete `bytecode` lo conoce.
- Las métricas se calculan sobre un modelo propio, por paquete y con tipos de primer nivel. Los tipos internos suman al que los contiene.
- Un ciclo es un grupo de paquetes que dependen unos de otros. Se informa una vez, con el recorrido más corto como ejemplo.
- Un paquete aislado no tiene inestabilidad ni distancia. En Python su distancia da 1, crítica.
- Si falta compilar algo no se mide nada, y el comando termina con código 3.
- Los límites son los de la versión Python hasta medirlos en proyectos Java. Los reemplaza la [0013](0013-limites-de-arquitectura.md).

## Consecuencias

- El análisis tarda alrededor de un segundo en proyectos de cientos de clases.
- Las dependencias que solo existen por una constante no aparecen, porque el compilador copia su valor.
- La distancia no distingue un paquete de datos inmutables de uno con lógica: los dos son concretos.
