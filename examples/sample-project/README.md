# Proyecto de ejemplo con defectos conocidos

Una clínica ficticia, mal escrita a propósito. Sirve para comprobar que cada agente encuentra lo que tiene que encontrar, y como material de clase. **No corrijas los defectos**: son los casos de prueba.

El archivo [`defectos-esperados.csv`](defectos-esperados.csv) lista cada defecto con cinco campos separados por `;`: el agente, la verificación que debe detectarlo, el archivo, el símbolo y el motivo.

| Paquete | Agente | Qué contiene |
| --- | --- | --- |
| `codigo` | CodeGuard | Problemas dentro de un archivo |
| `diseno` | DesignReviewer | Problemas de clases y de su colaboración |
| `arquitectura` | ArchitectAnalyst | Problemas entre paquetes |

El catálogo señala el defecto principal de cada caso. Un agente puede informar otros hallazgos en las mismas clases.

Los umbrales citados en los motivos son los de la versión Python. El ejemplo los fija en `softwarelimpio.toml` para que cada defecto quepa en una clase corta; los valores por defecto para Java son más amplios.

Para compilarlo, desde la raíz del repositorio:

```bash
./mvnw -f examples/sample-project/pom.xml verify
```
