# Java Developer Agent

Agente REST que analiza código Java 21 y Spring Boot usando Spring AI.

> Documentación ampliada (versión de Ollama, modelos descargados, tool calling y
> configuración) en [README.md](README.md).

## Requisitos

- JDK 21
- Maven 3.9+ (o el wrapper `./mvnw`)
- [Ollama](https://ollama.com) en `http://localhost:11434` con el modelo indicado en
  `src/main/resources/application.properties` (por defecto `qwen2.5-coder:3b`):

```bash
ollama pull qwen2.5-coder:3b
```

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

## Configuración

`src/main/resources/application.properties`:

| Propiedad | Valor |
|---|---|
| `spring.ai.ollama.base-url` | `http://localhost:11434` |
| `spring.ai.ollama.chat.options.model` | `qwen2.5-coder:3b` |
| `spring.ai.ollama.chat.options.temperature` | `0.2` |
| `server.port` | `8080` |

No se usa ninguna API key: el modelo se ejecuta en local con Ollama. Si en el futuro
se añade un proveedor con clave (OpenAI, etc.), guárdala en un `.env` fuera del
repositorio (ya está en `.gitignore`).

## Tests

```bash
./mvnw test
```

## Documentación de referencia

- [Apache Maven](https://maven.apache.org/guides/index.html)
- [Spring Boot Maven Plugin 3.4.13](https://docs.spring.io/spring-boot/3.4.13/maven-plugin)
- [Spring AI](https://docs.spring.io/spring-ai/reference/)

## Nota sobre el paquete

El paquete original `com.sinichi.java-developer-agent` no es válido como paquete Java,
por lo que el proyecto usa `com.sinichi.java_developer_agent`.
