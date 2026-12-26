# Software Limpio para Java

Control de calidad automatizado para Java en tres niveles: código (CodeGuard), diseño (DesignReviewer) y arquitectura (ArchitectAnalyst). Principios fundamentales y métricas objetivas para evaluar software en la era de la IA. Versión Java de [software_limpio](https://github.com/vvalotto/software_limpio).

> **Estado:** etapa 2 de 7. CodeGuard ya revisa estilo y complejidad; los otros dos agentes todavía no analizan código.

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
| `style` | Nombres, llaves, espacios, tabulaciones y largo de línea | Checkstyle |
| `complexity` | Métodos con complejidad ciclomática por encima del máximo | PMD |

CodeGuard nunca bloquea: termina con código 0 aunque haya hallazgos, y con 2 si los argumentos o la configuración no son válidos. Si no pudo leer algún archivo, el reporte dice que el análisis está incompleto.

La configuración es opcional y va en `softwarelimpio.toml`, en la raíz del proyecto analizado:

```toml
[codeguard]
max_cyclomatic_complexity = 10
max_line_length = 100
exclude_patterns = ["target", "build", ".git", "generated-sources"]

[codeguard.checks]
style = true
complexity = true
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
