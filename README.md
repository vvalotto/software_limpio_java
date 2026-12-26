# Software Limpio para Java

Control de calidad automatizado para Java en tres niveles: código (CodeGuard), diseño (DesignReviewer) y arquitectura (ArchitectAnalyst). Principios fundamentales y métricas objetivas para evaluar software en la era de la IA. Versión Java de [software_limpio](https://github.com/vvalotto/software_limpio).

> **Estado:** etapa 7 de 7. Los tres agentes funcionan y se descargan desde la [página de versiones](https://github.com/vvalotto/software_limpio_java/releases). Falta publicar el plugin de Maven en Maven Central.

Para usarlo en un proyecto propio, seguí la [guía paso a paso](docs/guias/usar-en-un-proyecto.md).

| Agente | Momento | Política |
| --- | --- | --- |
| CodeGuard | Pre-commit | Solo advierte |
| DesignReviewer | Pull request | Avisa; bloquea ante hallazgos críticos si el proyecto lo activa |
| ArchitectAnalyst | Fin de sprint | Informa métricas y tendencias; nunca bloquea |

## Cómo compilar

Hace falta Java 21 o posterior. Maven se descarga solo.

```bash
./mvnw verify
./mvnw -f examples/sample-project/pom.xml verify
```

## Cómo usar CodeGuard

Después de compilar:

```bash
java -jar codeguard/target/codeguard.jar src/                # reporte de texto
java -jar codeguard/target/codeguard.jar src/ --format json  # reporte JSON
java -jar codeguard/target/codeguard.jar --help
```

| Verificación | Qué revisa | Herramienta |
| --- | --- | --- |
| `security` | Claves de cifrado y vectores de inicialización escritos en el código | PMD |
| `style` | Nombres, llaves, espacios, tabulaciones y largo de línea | Checkstyle |
| `complexity` | Métodos con complejidad ciclomática por encima del máximo | PMD |
| `cognitive_complexity` | Métodos difíciles de seguir por su anidamiento | PMD |
| `imports` | Imports sin uso o repetidos | PMD |
| `dead_code` | Métodos y atributos privados y variables locales sin uso | PMD |
| `general_rules` | Errores frecuentes: `catch` vacío, textos comparados con `==`, `equals` sin `hashCode` y otros | PMD |
| `javadoc` | Clases y métodos públicos sin Javadoc, salvo getters, setters y `@Override` | Checkstyle |
| `spelling` | Ortografía en inglés. Desactivada por defecto; no corre en pre-commit | codespell |

La revisión de seguridad es básica: no reemplaza a un análisis específico, que llega con DesignReviewer.

CodeGuard nunca bloquea: termina con código 0 aunque haya hallazgos, y con 2 si los argumentos o la configuración no son válidos. Si no pudo leer algún archivo, el reporte dice que el análisis está incompleto.

La configuración es opcional y va en `softwarelimpio.toml`, en la raíz del proyecto analizado:

```toml
[codeguard]
max_cyclomatic_complexity = 10
max_cognitive_complexity = 15
max_line_length = 100
exclude_patterns = ["target", "build", ".git", "generated-sources"]

[codeguard.checks]
javadoc = false   # desactiva una verificación
spelling = true   # necesita codespell: pipx install codespell
```

Para aceptar un caso puntual de PMD, agregá `// NOPMD` con el motivo al final de la línea.

### En cada commit

```bash
java -jar codeguard/target/codeguard.jar --install-hook ruta/al/proyecto
```

Desde entonces, cada commit muestra los avisos de los archivos Java que incluye, sin impedirlo. El hook usa el JAR desde donde está: si lo movés o lo borrás, avisa y deja pasar el commit. Analiza los archivos como están en la carpeta, aunque hayas agregado al commit solo una parte de sus cambios. Si el repositorio ya tiene un hook de pre-commit, no lo modifica.

### En un proyecto que ya existe

```bash
java -jar codeguard/target/codeguard.jar --update-baseline ruta/al/proyecto
```

Guarda los hallazgos actuales en `codeguard-baseline.json`, en la raíz del proyecto. Conviene subirlo al repositorio. A partir de ahí se informan solo los nuevos, y el reporte dice cuántos se omiten. Un hallazgo conocido vuelve a aparecer si cambia la línea o si empeora.

## Cómo usar DesignReviewer

Primero hay que compilar el proyecto a revisar. Después:

```bash
java -jar designreviewer/target/designreviewer.jar src/main/java                # reporte de texto
java -jar designreviewer/target/designreviewer.jar src/main/java --format json  # reporte JSON
```

| Verificación | Qué revisa | Principio | Gravedad |
| --- | --- | --- | --- |
| `cbo` | Clases que dependen de demasiadas otras del mismo proyecto | | Crítico |
| `wmc` | Clases cuyos métodos suman demasiada complejidad | | Crítico |
| `dit` | Jerarquías con demasiados ancestros del propio proyecto | | Crítico |
| `circular_dependencies` | Pares de clases que dependen una de la otra | | Crítico |
| `god_object` | Clases con demasiados métodos públicos o demasiadas líneas | SRP | Crítico |
| `long_method` | Métodos con demasiadas líneas | SRP | Aviso |
| `feature_envy` | Métodos que usan más los datos de otro objeto que los propios | SRP | Aviso |
| `data_clumps` | Grupos de parámetros que se repiten en varios métodos | SRP | Aviso |
| `primitive_obsession` | Varios parámetros del mismo tipo básico, o un `Map<String, Object>` | SRP | Aviso |
| `long_parameter_list` | Métodos con demasiados parámetros | | Aviso |
| `lcom` | Clases con grupos de métodos sin relación (LCOM4) | | Aviso |
| `fan_out` | Archivos que importan de demasiados paquetes | | Aviso |
| `law_of_demeter` | Cadenas que recorren la estructura interna de otros objetos | | Aviso |
| `refused_bequest` | Métodos que anulan lo que heredan | LSP | Aviso |
| `fat_interface` | Interfaces que obligan a implementar demasiados métodos | ISP | Aviso, o crítico si duplican el máximo |
| `concrete_dependency` | Clases que crean sus colaboradores en lugar de recibirlos | DIP | Aviso |
| `spotbugs` | Errores, problemas de concurrencia y vulnerabilidades, con SpotBugs y Find Security Bugs | | Aviso, o crítico si SpotBugs lo considera de los más graves |

El reporte termina con el SOLID Scorecard, que cuenta los hallazgos por principio, y con el esfuerzo estimado. Ninguna verificación mide el principio abierto/cerrado (OCP), y el reporte lo aclara.

Por defecto ningún hallazgo bloquea. Para que el comando falle cuando haya críticos que no estén en la línea de base:

```toml
[designreviewer]
block = true
```

Antes de activarlo conviene revisar los críticos que ya existen. Los que se acepten se guardan con `--update-baseline`. Los límites se eligieron midiendo tres proyectos Java abiertos ([decisión 0009](docs/decisiones/0009-limites-para-java.md)), pero falta comprobarlos con una aplicación de negocio.

Conviene pasarle siempre todo el código fuente y no solo los archivos cambiados: varias verificaciones comparan clases entre sí.

`spotbugs` es la única que necesita las clases compiladas, y las busca en `target/classes` o en `build/classes/java/main`. No recibe las bibliotecas del proyecto, así que puede perder precisión en el código que las usa. Sus mensajes están en inglés.

| Código | Significado |
| --- | --- |
| 0 | El análisis se completó y nada bloquea |
| 1 | Hay críticos nuevos y el bloqueo está activado |
| 2 | Los argumentos o la configuración no son válidos |
| 3 | El análisis quedó incompleto: no pudo leer algún archivo o falta compilar. Sale así aunque el bloqueo esté apagado |

La línea de base funciona igual que en CodeGuard y se guarda en `designreviewer-baseline.json`. La configuración va en el mismo `softwarelimpio.toml`. Estos son los valores por defecto:

```toml
[designreviewer]
max_cbo = 10
max_lcom = 1
max_wmc = 50
max_dit = 5
max_fan_out = 10
max_god_object_methods = 20
max_god_object_lines = 500
max_method_lines = 30
max_parameters = 5
max_demeter_depth = 1
max_abstract_methods = 5
max_concrete_dependencies = 2
# Los mínimos avisan cuando se alcanzan.
min_data_clump_size = 3
min_data_clump_occurrences = 2
min_primitive_params = 3
min_feature_envy_accesses = 3
exclude_patterns = ["src/test", "target", "build", ".git", "generated-sources"]
```

Para desactivar una verificación:

```toml
[designreviewer.checks]
spotbugs = false
```

## Cómo usar ArchitectAnalyst

Mide el proyecto entero, así que conviene darle siempre la misma carpeta raíz. Primero hay que compilar y correr las pruebas del proyecto a analizar. Después, desde su carpeta:

```bash
java -jar ruta/a/architectanalyst.jar . --sprint-id sprint-12                # reporte de texto
java -jar ruta/a/architectanalyst.jar . --sprint-id sprint-12 --format json  # reporte JSON
```

El JAR queda en `architectanalyst/target/architectanalyst.jar`.

| Verificación | Qué mide | Gravedad |
| --- | --- | --- |
| `dependency_cycles` | Paquetes que dependen unos de otros en círculo | Crítico |
| `layer_violations` | Clases que usan una capa prohibida para la suya. Solo si se declaran las capas | Crítico |
| `distance` | D: distancia al equilibrio entre abstracción y estabilidad | Aviso, o crítico si pasa el segundo límite |
| `instability` | I: parte de las relaciones de un paquete que son hacia afuera | Aviso, si otro paquete lo usa |
| `relational_cohesion` | H: relaciones entre los tipos de un paquete | Aviso |
| `god_package` | Paquetes con demasiados tipos o de los que dependen demasiados otros | Aviso |
| `coverage` | Líneas cubiertas por las pruebas, según el reporte XML de JaCoCo | Aviso |
| `coupling` | Ca y Ce: paquetes que usan a cada uno y paquetes que usa | Informa |
| `abstractness` | A: parte de los tipos que son interfaces o clases abstractas | Informa |

Mide las clases compiladas de `target/classes` o `build/classes/java/main`. Dos límites para interpretar los valores: el bytecode no conserva el uso de constantes, y la distancia castiga a los paquetes con muchas clases de datos aunque casi no cambien.

### Tendencias

Cada corrida completa se guarda en `.quality_control/architecture.jsonl`, junto a `softwarelimpio.toml` o, si no existe, en la carpeta actual, y la siguiente informa qué mejoró y qué empeoró. Conviene subir ese archivo al repositorio, para que todo el equipo compare contra lo mismo.

- Con `--sprint-id` compara con la última corrida de otro sprint, aunque repitas el análisis varias veces. Sin él, con la última corrida.
- Solo compara corridas hechas sobre las mismas rutas.
- Ca, Ce y A no tienen límite: el reporte JSON dice si cambiaron, pero no si es mejor o peor.
- Si el reporte de cobertura falta o es anterior a la última compilación, avisa y no guarda ningún valor.

| Código | Significado |
| --- | --- |
| 0 | El análisis se completó, haya o no hallazgos |
| 2 | Los argumentos, la configuración o el historial no son válidos |
| 3 | El análisis quedó incompleto, por ejemplo porque falta compilar, y no se guardó |

### Configuración

Estos son los valores por defecto, elegidos midiendo tres proyectos Java ([decisión 0013](docs/decisiones/0013-limites-de-arquitectura.md)):

```toml
[architectanalyst]
max_instability = 0.8
max_distance_warning = 0.5
max_distance_critical = 0.7
min_relational_cohesion = 1
max_package_classes = 30
max_package_ca = 10
min_coverage = 80
history_path = ".quality_control/architecture.jsonl"
exclude_patterns = ["src/test", "target", "build", ".git", "generated-sources"]
```

Lo que sigue es opcional:

```toml
[architectanalyst]
coverage_report_path = "informes/target/site/jacoco-aggregate/jacoco.xml"  # si no está en cada módulo

# Cada capa y las capas de las que puede depender. El nombre es una parte del nombre del paquete.
[architectanalyst.layers]
dominio = []
aplicacion = ["dominio"]
infraestructura = ["aplicacion", "dominio"]

# Paquetes terminales: avisa si otros dependen de ellos, y no si son inestables.
[architectanalyst.layer_roles]
cli = "leaf"
```

## Cómo usarlos desde Maven

El plugin ejecuta los mismos agentes sin descargar los JAR. Todavía no está en Maven Central: primero hay que instalarlo desde este repositorio con `./mvnw install`. En el `pom.xml` raíz del proyecto a revisar:

```xml
<plugin>
  <groupId>io.github.vvalotto.softwarelimpio</groupId>
  <artifactId>softwarelimpio-maven-plugin</artifactId>
  <version>0.1.0-SNAPSHOT</version>
</plugin>
```

Después, desde la carpeta de ese `pom.xml`:

```bash
mvn softwarelimpio:codeguard
mvn verify softwarelimpio:designreviewer
mvn verify softwarelimpio:architectanalyst -Dsoftwarelimpio.sprintId=sprint-12
```

Cada uno corre una sola vez para todos los módulos. Usan la misma configuración, las mismas líneas de base y el mismo historial que los JAR. Maven falla solo cuando el comando equivalente termina con un código distinto de 0.

| Propiedad | Efecto |
| --- | --- |
| `-Dsoftwarelimpio.updateBaseline=true` | CodeGuard y DesignReviewer guardan la línea de base |
| `-Dsoftwarelimpio.sprintId=…` | Identifica el sprint en ArchitectAnalyst |
| `-Dsoftwarelimpio.skip=true` | No ejecuta los agentes |

## Estructura

| Carpeta | Contenido |
| --- | --- |
| `core` | Contratos, hallazgos, configuración y reportes comunes |
| `codeguard`, `designreviewer`, `architectanalyst` | Un módulo por agente |
| `maven-plugin` | Plugin para ejecutar los agentes desde Maven |
| `acceptance-tests` | Pruebas de los agentes contra el proyecto de ejemplo |
| `examples/sample-project` | Proyecto con [defectos conocidos](examples/sample-project/README.md) |
| `docs/guias` | [Guía para usarlo en un proyecto](docs/guias/usar-en-un-proyecto.md) |
| `licenses` | Licencias de las bibliotecas incluidas en los ejecutables |
| `docs/decisiones` | [Registro de decisiones](docs/decisiones/README.md) |

## Licencia

[MIT](LICENSE). Los ejecutables incluyen bibliotecas con [sus propias licencias](licenses/LEEME.txt).
