# 0010. El bloqueo es opcional y está apagado

- **Fecha:** 2026-12-26
- **Estado:** Aceptada. Ajusta la [0003](0003-bloqueo-despues-de-calibrar.md)

## Contexto

Los límites se midieron con proyectos abiertos, pero todavía no con una aplicación de negocio. Esperarla dejaría el bloqueo sin probar y frenaría las etapas siguientes.

## Decisión

Cada proyecto activa el bloqueo con `block = true` en `[designreviewer]`. Por defecto está apagado.

- Solo bloquean los hallazgos críticos que no están en la línea de base, con código 1.
- Un análisis incompleto termina con código 3, esté o no activado el bloqueo, y tiene prioridad sobre el código 1.

## Consecuencias

- El bloqueo se puede probar en un proyecto sin afectar a los demás.
- Queda pendiente comprobar los límites con una aplicación de negocio antes de pensar en activarlo por defecto.
