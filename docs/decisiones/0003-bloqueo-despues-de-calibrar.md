# 0003. No bloquear pull requests hasta calibrar

- **Fecha:** 2026-12-26
- **Estado:** Aceptada. Ajustada por la [0010](0010-bloqueo-opcional.md)

## Contexto

Los umbrales de la versión Python no se pueden copiar sin más: en Spring PetClinic, 4 de 25 tipos superan un CBO de 5 medido con PMD.

## Decisión

DesignReviewer empieza en modo aviso. El bloqueo se activa cuando los umbrales se hayan calibrado con proyectos Java reales.

## Consecuencias

- Las primeras versiones no detienen ningún merge.
- Un análisis incompleto se informa como tal y nunca como aprobado.
