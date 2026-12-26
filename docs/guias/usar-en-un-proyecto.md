# Usar Software Limpio en un proyecto Java

Esta guía lleva un proyecto existente desde cero hasta tener los tres agentes funcionando. Se puede parar después de cualquier paso: cada uno sirve por sí solo.

| Paso | Agente | Qué queda funcionando |
| --- | --- | --- |
| 1 | | Los tres programas descargados |
| 2 | CodeGuard | Avisos en cada commit |
| 3 | DesignReviewer | Revisión del diseño en tu máquina |
| 4 | DesignReviewer | Revisión en cada pull request de GitHub |
| 5 | ArchitectAnalyst | Medición de la arquitectura en cada sprint |

## Qué hace falta

- Java 21 o posterior para ejecutar los agentes. Se comprueba con `java -version`.
- Un proyecto Java en un repositorio Git, que compile con Maven o Gradle.
- Linux o macOS. En Windows no está probado.

Los comandos se escriben en la terminal. En macOS está en Aplicaciones, Utilidades, Terminal.

## 1. Descargar los programas

Son tres archivos y no hay instalador. Este bloque los guarda en la carpeta `software-limpio` de tu usuario:

```bash
mkdir -p ~/software-limpio
cd ~/software-limpio
for agente in codeguard designreviewer architectanalyst; do
  curl -fLO "https://github.com/vvalotto/software_limpio_java/releases/latest/download/$agente.jar"
done
java -jar codeguard.jar --version
```

El último comando tiene que mostrar el número de versión. También se pueden bajar a mano desde la [página de versiones](https://github.com/vvalotto/software_limpio_java/releases).

Ahora entrá en la carpeta de tu proyecto. Todo lo que sigue se ejecuta desde ahí:

```bash
cd ruta/a/tu/proyecto
```

## 2. CodeGuard: avisos en cada commit

Mirá qué encuentra hoy:

```bash
java -jar ~/software-limpio/codeguard.jar src/main/java
```

En un proyecto con historia van a ser muchos hallazgos. No hace falta corregirlos para empezar: se guardan como línea de base y desde ahí solo se informan los nuevos.

```bash
java -jar ~/software-limpio/codeguard.jar --update-baseline .
java -jar ~/software-limpio/codeguard.jar --install-hook .
git add codeguard-baseline.json
git commit -m "Línea de base de CodeGuard"
```

Desde ahora, cada commit con archivos Java muestra sus avisos y nunca se impide. El hook vive en tu copia del repositorio: cada integrante del equipo lo instala en la suya. La línea de base se comparte.

## 3. DesignReviewer: revisar el diseño

Necesita el proyecto compilado. Con Maven:

```bash
mvn compile
java -jar ~/software-limpio/designreviewer.jar src/main/java
```

Con Gradle, el primer comando es `./gradlew classes`. Si el proyecto tiene varios módulos, pasale la carpeta de código de cada uno: `modulo-a/src/main/java modulo-b/src/main/java`.

Empezá por los críticos. Para cada uno, decidí si se corrige, si se acepta o si el límite no va con tu proyecto. Los límites se cambian en `softwarelimpio.toml`, en la raíz:

```toml
[designreviewer]
max_method_lines = 40
```

Lo que quede se guarda como línea de base:

```bash
java -jar ~/software-limpio/designreviewer.jar --update-baseline .
git add designreviewer-baseline.json
git commit -m "Línea de base de DesignReviewer"
```

Si creaste `softwarelimpio.toml`, agregalo también al repositorio.

## 4. DesignReviewer en cada pull request

Creá el archivo `.github/workflows/designreviewer.yml`:

```yaml
name: DesignReviewer

on:
  pull_request:

permissions:
  contents: read

jobs:
  design:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-java@v6
        with:
          distribution: temurin
          java-version: '21'
          cache: maven
      - name: Compilar
        run: mvn --batch-mode compile
      - name: Revisar el diseño
        run: |
          curl -fsSLO https://github.com/vvalotto/software_limpio_java/releases/download/v0.1.0/designreviewer.jar
          java -jar designreviewer.jar src/main/java
```

Acá la versión está fija a propósito: una versión nueva puede traer verificaciones nuevas, y conviene decidir cuándo adoptarla. El reporte se lee en la pestaña Checks del pull request.

Por defecto los hallazgos no hacen fallar el control. Sí falla si el análisis queda incompleto, por ejemplo porque faltó compilar. Cuando los avisos de varias semanas te resulten razonables, podés activar el bloqueo:

```toml
[designreviewer]
block = true
```

Con eso el control falla ante un crítico que no esté en la línea de base. Para que además impida el merge, hay que marcarlo como obligatorio en GitHub: Settings, Branches, regla de `main`, "Require status checks to pass".

## 5. ArchitectAnalyst al final de cada sprint

Necesita el proyecto compilado y, para medir la cobertura, el reporte de JaCoCo. Si tu proyecto Maven no lo tiene, agregá esto dentro de `<build><plugins>` en el `pom.xml`:

```xml
<plugin>
  <groupId>org.jacoco</groupId>
  <artifactId>jacoco-maven-plugin</artifactId>
  <version>0.8.16</version>
  <executions>
    <execution>
      <goals>
        <goal>prepare-agent</goal>
      </goals>
    </execution>
    <execution>
      <id>report</id>
      <phase>verify</phase>
      <goals>
        <goal>report</goal>
      </goals>
    </execution>
  </executions>
</plugin>
```

Al cerrar el sprint:

```bash
mvn verify
java -jar ~/software-limpio/architectanalyst.jar . --sprint-id sprint-1
git add .quality_control/architecture.jsonl
git commit -m "Medición de arquitectura del sprint 1"
```

La primera corrida solo deja el punto de partida. Desde la segunda, el reporte dice qué mejoró y qué empeoró respecto del sprint anterior. Esa tendencia dice más que el valor aislado.

Si tu proyecto tiene capas, vale la pena declararlas: es la verificación que más se acerca a tus propias reglas.

```toml
[architectanalyst.layers]
dominio = []
aplicacion = ["dominio"]
infraestructura = ["aplicacion", "dominio"]
```

Cada nombre es una parte del nombre del paquete, y la lista dice de qué capas puede depender.

## Problemas frecuentes

| Qué pasa | Por qué | Qué hacer |
| --- | --- | --- |
| `UnsupportedClassVersionError` | Java es anterior al 21 | Instalar Java 21 o posterior |
| DesignReviewer termina con código 3 | Falta compilar o no pudo leer un archivo | Compilar de nuevo; el reporte dice cuál es el archivo |
| "CodeGuard no se ejecutó: falta…" al hacer un commit | Se movió o se borró `codeguard.jar` | Volver a ponerlo ahí, o repetir `--install-hook` desde el lugar nuevo |
| `--install-hook` dice que ya existe otro hook | El proyecto usa otro hook de pre-commit | Agregar a mano, en ese hook, una llamada a `codeguard.jar` |
| ArchitectAnalyst no informa cobertura | Falta el reporte de JaCoCo o es anterior a la última compilación | Ejecutar `mvn verify` y repetir |
| Un hallazgo no corresponde | Ninguna regla acierta siempre | Ajustar el límite, desactivar la verificación o aceptarlo en la línea de base |

## Actualizar

Repetí el paso 1: los archivos nuevos reemplazan a los anteriores y el hook sigue funcionando. En el pull request, cambiá el número de versión del archivo del paso 4.

El detalle de cada verificación y de la configuración está en el [README](../../README.md).
