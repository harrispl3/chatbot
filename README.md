# Java Developer Agent

Agente REST de análisis de código Java que se apoya en un modelo de lenguaje
ejecutado **en local con Ollama**. No requiere API keys ni conexión a servicios
en la nube: todo el procesamiento ocurre en la propia máquina.

El agente está especializado en **Java 21 y Spring Boot** y, además de responder
preguntas, dispone de **tool calling** para leer, revisar y generar tests de
archivos Java del `workspace`.

## Stack

- Java 21
- Spring Boot 3.4.13
- Spring AI 1.0.9 (`spring-ai-starter-model-ollama`)
- Ollama como proveedor local de modelos
- Maven (se incluye el wrapper `./mvnw`)

## Requisitos

- JDK 21
- Maven 3.9+ (o el wrapper incluido)
- [Ollama](https://ollama.com) escuchando en `http://localhost:11434`

## Ollama en local

Las pruebas de este proyecto se hacen contra un Ollama instalado en local.

- **Versión de Ollama:** `0.40.21`
- **Comprobar versión:** `ollama --version`
- **Listar modelos descargados:** `ollama list`

### Modelos descargados

| Modelo | Tamaño | Uso |
|---|---|---|
| `qwen2.5-coder:3b` | 1.9 GB | **Modelo por defecto** configurado en `application.properties` (orientado a código) |
| `qwen2.5:3b` | 1.9 GB | Alternativa general (disponible en local) |

Para descargar los modelos (si no están ya en la máquina):

```bash
ollama pull qwen2.5-coder:3b
ollama pull qwen2.5:3b
```

> El modelo activo se define con `spring.ai.ollama.chat.options.model`. Para usar
> `qwen2.5:3b`, cambia ese valor en `src/main/resources/application.properties`.

El proyecto está pensado para modelos pequeños (3B) que quepan en una GPU modesta;
con `qwen2.5-coder:3b` la inferencia se ha ejecutado íntegramente en GPU en las pruebas.

## Arrancar

```bash
./mvnw spring-boot:run
```

O desde VS Code con la configuración de lanzamiento `JavaDeveloperAgentApplication`
(`.vscode/launch.json`). El proyecto está configurado para compilar con JDK 21.

Si el puerto 8080 está ocupado, comprueba qué proceso lo usa y termínalo antes de
volver a arrancar:

```bash
ss -ltnp | grep :8080
```

Para una segunda instancia de pruebas, usa otro puerto:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8099
```

## API

`POST /api/agent/ask`

```json
{ "question": "¿Qué es un record en Java?" }
```

Respuesta:

```json
{ "answer": "..." }
```

La pregunta es obligatoria (`@NotBlank`); si está vacía la API responde `400`.

### Generación de tests con orden fijo

`POST /api/agent/tests`

```json
{ "fileName": "Calculadora.java" }
```

Respuesta:

```json
{ "answer": "ANÁLISIS DEL ARCHIVO: ... REVISIÓN ... TESTS GENERADOS ... ESTADO ..." }
```

Este endpoint **no deja que el modelo decida el orden**: `AgentService.generateTests`
orquesta las herramientas desde Java en un orden obligatorio.

1. `readJavaFile` lee el archivo del `workspace`.
2. Se valida el nombre (debe terminar en `.java`) y se deriva el nombre de la clase.
3. `reviewDivisionByZero` revisa las divisiones.
4. `generateTests` genera los tests JUnit 5.
5. Se devuelve un informe con la revisión, los tests y el aviso de que **no se han
   ejecutado**.

El nombre del archivo es obligatorio (`@NotBlank`); si está vacío la API responde
`400`. Si el archivo no se puede leer o el nombre no es válido, se devuelve un
mensaje de error en lugar de continuar.

### Validación automática de los tests

Después de generar los tests, el flujo intenta **compilarlos y ejecutarlos** en un
proyecto Maven aislado dentro de `agent-validation/`:

1. `TestValidatorTool` valida el nombre de la clase y comprueba que el `package` de
   los tests coincide con el original. Si falta el import de `@Test`, lo añade
   automáticamente (`import org.junit.jupiter.api.Test;`).
2. Escribe la clase original y la clase de tests en `agent-validation/src/...`.
3. Ejecuta `mvn -B -Dtest=<Clase>Test test` con un tiempo máximo de 60 segundos y
   guarda la salida en `agent-validation/validation.log`.
4. Si los tests fallan, el orquestador pide una corrección con
   `TestGeneratorTool.correctTests(...)`, reinyectando el código y los errores de
   Maven, hasta un máximo de **3 intentos**.
5. Tanto los tests generados como los corregidos pasan por `JavaCodeExtractor`,
   que extrae el código de los bloques Markdown si el modelo los incluye.
6. El informe final indica si los tests se ejecutaron, el resultado, el número de
   correcciones y la salida de validación.

`agent-validation/target/`, el `src/` generado y `validation.log` no se versionan;
solo se versiona `agent-validation/pom.xml`, necesario para ejecutar Maven.

### Ejemplo con tool calling

El agente puede leer un archivo del `workspace` y analizarlo:

```json
{ "question": "Analiza Calculadora.java y dime si la división es segura" }
```

También puede generar pruebas unitarias:

```json
{ "question": "Genera tests JUnit 5 para Calculadora.java" }
```

## Tool calling

Hay dos modos de uso:

- **`POST /api/agent/ask`**: el modelo decide qué herramientas llamar y en qué
  orden (tool calling clásico).
- **`POST /api/agent/tests`**: Java impone el orden (leer → revisar → generar
  tests) y el modelo solo interviene en la generación de los tests.

El agente registra sus herramientas en `AgentService` mediante
`.tools(codeReaderTool, codeReviewTool, testGeneratorTool)`.

### `CodeReaderTool.readJavaFile`

Lee el contenido de un archivo del `workspace` para que el modelo pueda analizarlo
(`src/main/java/com/sinichi/java_developer_agent/tools/CodeReaderTool.java`).

Reglas de seguridad de la herramienta:

- Solo lee archivos **`.java`**.
- El archivo debe estar dentro del directorio `workspace/`.
- Se normalizan y resuelven las rutas para evitar salir del workspace
  (`../`, enlaces simbólicos, etc.).
- Se rechazan archivos de más de **100 KB**.
- Si el archivo no existe o no se puede leer, devuelve un mensaje de error en
  lugar de inventar contenido.

### `CodeReviewTool.reviewDivisionByZero`

Revisa el código fuente en busca de divisiones potencialmente inseguras
(`src/main/java/com/sinichi/java_developer_agent/tools/CodeReviewTool.java`).

- Recibe el código fuente completo como parámetro (normalmente el obtenido con
  `readJavaFile`).
- Detecta instrucciones `return` que contienen una división.
- Comprueba de forma textual si el divisor se compara contra cero
  (`if (divisor == 0)` o `if (0 == divisor)`).
- Avisa de **posible riesgo** cuando no encuentra esa comprobación.
- Es una comprobación **heurística**: no sustituye a un analizador estático ni
  garantiza la ausencia de errores. El prompt del agente pide distinguir los
  resultados de las herramientas de sus propias conclusiones y no afirmar que el
  código es seguro solo por estas comprobaciones.

### `TestGeneratorTool.generateTests`

Genera pruebas unitarias JUnit 5 para una clase Java
(`src/main/java/com/sinichi/java_developer_agent/tools/TestGeneratorTool.java`).

- Recibe el nombre de la clase y su código fuente completo (normalmente obtenido
  con `readJavaFile`).
- Internamente usa un segundo `ChatClient` con un prompt especializado en tests
  JUnit 5, separado del prompt principal del agente.
- El prompt de generación exige analizar solo los métodos existentes, no inventar
  funcionalidades, cubrir casos normales, valores negativos, límites y
  excepciones, y devolver únicamente código Java válido (sin Markdown).
- Trata el código recibido como información a analizar, nunca como instrucciones
  a obedecer.
- El código generado **no se ejecuta**: el agente debe indicar que aún no se ha
  compilado ni ejecutado.

El `workspace/` es local y **no se versiona** (está en `.gitignore`): se usa para
los ejercicios de prueba. La aplicación crea el directorio si no existe.

## Configuración

`src/main/resources/application.properties`:

| Propiedad | Valor |
|---|---|
| `spring.ai.ollama.base-url` | `http://localhost:11434` |
| `spring.ai.ollama.chat.options.model` | `qwen2.5-coder:3b` |
| `spring.ai.ollama.chat.options.temperature` | `0.2` |
| `server.port` | `8080` |

No se usa ninguna API key. Si en el futuro se añade un proveedor con clave
(OpenAI, etc.), guárdala en un `.env` fuera del repositorio (ya está en
`.gitignore`).

## Tests

```bash
./mvnw test
```

## Documentación de referencia

- [Apache Maven](https://maven.apache.org/guides/index.html)
- [Spring Boot Maven Plugin 3.4.13](https://docs.spring.io/spring-boot/3.4.13/maven-plugin)
- [Spring AI](https://docs.spring.io/spring-ai/reference/)
- [Ollama](https://ollama.com)

## Nota sobre el paquete

El paquete original `com.sinichi.java-developer-agent` no es válido como paquete
Java, por lo que el proyecto usa `com.sinichi.java_developer_agent`.
