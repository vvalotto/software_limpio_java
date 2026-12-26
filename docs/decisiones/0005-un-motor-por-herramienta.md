# 0005. Un motor por herramienta, no una clase por verificación

- **Fecha:** 2026-12-26
- **Estado:** Aceptada

## Contexto

En la versión Python cada verificación es una clase que lanza su propio proceso por cada archivo. En Java, arrancar la herramienta y leer el código es lo más caro.

## Decisión

CodeGuard trabaja con motores (`CheckEngine`), uno por herramienta. Cada motor declara qué verificaciones ofrece y recibe todos los archivos juntos. Se registran con `ServiceLoader`.

## Consecuencias

- Agregar otra regla de PMD no agrega otra lectura del código.
- El límite de tiempo vale para la corrida completa y se controla entre motores: el que está en curso termina.
- Un archivo ilegible o un motor que falla deja el análisis marcado como incompleto. CodeGuard termina igual con código 0, porque nunca bloquea.
- Si un motor necesita bibliotecas que también usa otro agente, el adaptador pasa a un módulo compartido.
