# 0013. Límites de ArchitectAnalyst para Java

- **Fecha:** 2026-12-26
- **Estado:** Aceptada. Ajusta la [0011](0011-arquitectura-con-archunit.md)

## Contexto

Con los límites de la versión Python casi todos los paquetes reciben algún aviso, y entonces el aviso no dice nada. Se midió con maven-core, tres módulos de JUnit y seis de Kill Bill, un sistema de facturación:

| Proyecto | Paquetes | Con algún hallazgo, antes | Con algún hallazgo, después | Distancia crítica, antes | Distancia crítica, después |
| --- | --- | --- | --- | --- | --- |
| maven-core 3.9.11 | 57 | 95 % | 51 % | 23 % | 14 % |
| JUnit 6.1.3 | 15 | 100 % | 60 % | 27 % | 20 % |
| Kill Bill 0.24.10 | 64 | 88 % | 56 % | 23 % | 14 % |

## Decisión

| Límite | Python | Java |
| --- | --- | --- |
| `max_distance_warning` | 0,3 | 0,5 |
| `max_distance_critical` | 0,5 | 0,7 |
| `min_relational_cohesion` | 1,5 | 1 |
| `max_package_classes` | 20 | 30 |

La inestabilidad se avisa solo si otro paquete depende del medido. Si nadie lo usa vale siempre 1, y es lo normal en un punto de entrada.

El resto no cambia. El proyecto de ejemplo conserva límites más estrictos para mostrar cada defecto con pocas clases.

## Consecuencias

- Más de la mitad de los paquetes sigue con algún hallazgo. ArchitectAnalyst no bloquea, así que importa más la tendencia que el valor.
- Kill Bill se midió incompleto: faltan los módulos que no se pudieron descargar.
- Queda pendiente comprobarlos con un proyecto propio.
