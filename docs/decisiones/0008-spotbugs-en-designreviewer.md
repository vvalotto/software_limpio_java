# 0008. SpotBugs corre dentro de DesignReviewer y exige el proyecto compilado

- **Fecha:** 2026-12-26
- **Estado:** Aceptada. Ajusta la [0002](0002-reutilizar-herramientas.md)

## Contexto

La revisión de seguridad de CodeGuard es básica. El análisis fuerte necesita las clases compiladas, que en un pull request ya existen. Falta decidir qué pasa cuando no están.

## Decisión

- SpotBugs y Find Security Bugs corren en el mismo proceso que el resto. Solo el paquete `bytecode` los conoce.
- Solo se informan errores, problemas de concurrencia y de seguridad.
- Si faltan las clases compiladas, o son más viejas que el código, el análisis queda incompleto y termina con código 3. Quien no quiera compilar desactiva `spotbugs`.
- Las dependencias entre pares de clases se buscan en el modelo del código fuente y no con ArchUnit, que queda para ArchitectAnalyst.

## Consecuencias

- Nunca se aprueba un pull request que no se revisó completo.
- SpotBugs pasa a ser la parte más lenta: tarda varios segundos.
- Sin las bibliotecas del proyecto analizado, SpotBugs pierde precisión. Se revisará en la calibración.
- SpotBugs y Find Security Bugs tienen licencia LGPL. Antes de publicar el ejecutable hay que incluir sus avisos de licencia.
