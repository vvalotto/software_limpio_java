# Software Limpio para Java

Control de calidad automatizado para Java en tres niveles: código (CodeGuard), diseño (DesignReviewer) y arquitectura (ArchitectAnalyst). Principios fundamentales y métricas objetivas para evaluar software en la era de la IA. Versión Java de [software_limpio](https://github.com/vvalotto/software_limpio).

> **Estado:** etapa 5 de 7. CodeGuard está completo. DesignReviewer tiene todas sus verificaciones y solo avisa, salvo que el proyecto active el bloqueo. ArchitectAnalyst todavía no analiza código.

| Agente | Momento | Política |
| --- | --- | --- |
| CodeGuard | Pre-commit | Solo advierte |
| DesignReviewer | Pull request | Avisa; bloquea ante hallazgos críticos si el proyecto lo activa |
| ArchitectAnalyst | Fin de sprint | Informa tendencias |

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

## Estructura

| Carpeta | Contenido |
| --- | --- |
| `core` | Contratos, hallazgos, configuración y reportes comunes |
| `codeguard`, `designreviewer`, `architectanalyst` | Un módulo por agente |
| `acceptance-tests` | Pruebas de los agentes contra el proyecto de ejemplo |
| `examples/sample-project` | Proyecto con [defectos conocidos](examples/sample-project/README.md) |
| `docs/decisiones` | [Registro de decisiones](docs/decisiones/README.md) |

## Licencia

[MIT](LICENSE)
