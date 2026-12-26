# 0006. Qué corre CodeGuard en cada commit

- **Fecha:** 2026-12-26
- **Estado:** Aceptada

## Contexto

En la versión Python, pre-commit deja afuera varias verificaciones porque cada una suma segundos. En Java comparten la lectura del código: las ocho que usan PMD o Checkstyle tardan unos 2 segundos en 30 archivos.

La ortografía es distinta. codespell es un programa externo que solo conoce el inglés: sobre este repositorio, con comentarios en español, marcó más de 30 palabras y la única falta real era la plantada en el ejemplo.

## Decisión

- Pre-commit ejecuta todas las verificaciones menos `spelling`, que además está desactivada por defecto.
- Javadoc se revisa con Checkstyle en lugar de una regla propia, y se informa cada elemento sin documentar en lugar de un porcentaje por archivo.
- La línea de base reconoce los hallazgos por el texto de la línea, no por su número.
- La versión de Saxon queda fija en la que usa PMD. Checkstyle trae una más nueva, con la que fallan las reglas XPath de PMD.

## Consecuencias

- La prioridad de cada verificación ya no filtra nada en pre-commit, salvo la ortografía. Se conserva para ordenar la ejecución y para verificaciones futuras más lentas.
- Al actualizar PMD o Checkstyle hay que revisar la versión de Saxon.
- La línea de base contiene fragmentos del código analizado.
