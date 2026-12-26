# 0012. El historial es un archivo de texto y las tendencias tienen sentido

- **Fecha:** 2026-12-26
- **Estado:** Aceptada

## Contexto

La versión Python guarda cada corrida en SQLite y toma toda suba como un deterioro, también la de la cobertura y la de la cohesión. Además guarda solo los valores que superan un límite, así que una métrica que se corrige desaparece sin mostrar la mejora.

## Decisión

- El historial es un archivo con una corrida por línea, en JSON. No agrega dependencias, se puede leer y comparar en Git, y dos ramas se fusionan fácilmente.
- Se guardan todos los valores medidos, estén o no dentro del límite.
- Cada métrica declara si es mejor que baje o que suba. Las que no tienen límite solo informan que cambiaron.
- Con un sprint indicado, se compara con la última corrida de otro sprint.
- Una corrida incompleta no se guarda, y un valor que no se pudo medir no se reemplaza por cero.

## Consecuencias

- El historial de la versión Python no se puede continuar.
- Los totales de ciclos y de violaciones de capas también se guardan, así que se ve cuándo se resuelven.
- El archivo crece con cada corrida: unos 6 KB para un proyecto de 11 paquetes.
