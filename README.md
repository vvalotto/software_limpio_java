# Software Limpio para Java

Control de calidad automatizado para Java en tres niveles: código (CodeGuard), diseño (DesignReviewer) y arquitectura (ArchitectAnalyst). Principios fundamentales y métricas objetivas para evaluar software en la era de la IA. Versión Java de [software_limpio](https://github.com/vvalotto/software_limpio).

> **Estado:** etapa 4 de 7. CodeGuard está completo. DesignReviewer ya tiene 5 de sus 16 verificaciones, en modo aviso. ArchitectAnalyst todavía no analiza código.

| Agente | Momento | Política |
| --- | --- | --- |
| CodeGuard | Pre-commit | Solo advierte |
| DesignReviewer | Pull request | Bloquea ante hallazgos críticos, una vez calibrado |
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

```bash
java -jar designreviewer/target/designreviewer.jar src/                # reporte de texto
java -jar designreviewer/target/designreviewer.jar src/ --format json  # reporte JSON
```

| Verificación | Qué revisa | Principio | Gravedad |
| --- | --- | --- | --- |
| `cbo` | Clases que dependen de demasiadas otras, sin contar la biblioteca estándar | | Crítico |
| `lcom` | Clases con grupos de métodos sin relación (LCOM4) | | Aviso |
| `refused_bequest` | Métodos que anulan lo que heredan | LSP | Aviso |
| `fat_interface` | Interfaces que obligan a implementar demasiados métodos | ISP | Aviso, o crítico si duplican el máximo |
| `concrete_dependency` | Clases que crean sus colaboradores en lugar de recibirlos | DIP | Aviso |

Por ahora ningún hallazgo bloquea. **Los límites son los de la versión Python y no están calibrados:** el de `cbo` marca como críticas muchas clases normales de Java.

Termina con código 0 si completó el análisis, 2 si los argumentos o la configuración no son válidos y 3 si quedó incompleto, por ejemplo porque no pudo leer un archivo. Conviene darle todo el código del proyecto, porque algunas verificaciones comparan clases entre sí.

La línea de base funciona igual que en CodeGuard y se guarda en `designreviewer-baseline.json`. La configuración va en el mismo `softwarelimpio.toml`:

```toml
[designreviewer]
max_cbo = 5
max_lcom = 1
max_abstract_methods = 5
max_concrete_dependencies = 2
exclude_patterns = ["src/test", "target", "build", ".git", "generated-sources"]

[designreviewer.checks]
lcom = false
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
