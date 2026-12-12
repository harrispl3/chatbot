package com.sinichi.java_developer_agent.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import com.sinichi.java_developer_agent.tools.CodeReaderTool;
import com.sinichi.java_developer_agent.tools.CodeReviewTool;
import com.sinichi.java_developer_agent.tools.TestGeneratorTool;

@Service 
public class AgentService {

    private final ChatClient chatClient;
    private final CodeReaderTool codeReaderTool;
    private final CodeReviewTool codeReviewTool;
    private final TestGeneratorTool testGeneratorTool;
    
    public AgentService(ChatClient.Builder builder, CodeReaderTool codeReaderTool, CodeReviewTool codeReviewTool,
        TestGeneratorTool testGeneratorTool){
        
        this.codeReaderTool = codeReaderTool;
        this.codeReviewTool = codeReviewTool;
        this.testGeneratorTool = testGeneratorTool;
        
        this.chatClient = builder.defaultSystem("""
            Eres Java Developer Agent.
            Especialista en Java 21 y Spring Boot.

            Analiza el código con rigor.
            No inventes errores ni contenido de archivos.

            REGLAS:
                - Para analizar un archivo, utiliza readJavaFile.
                - Los archivos están dentro de workspace.
                - El parámetro filePath debe contener únicamente
                    el nombre del archivo.
                - No inventes rutas.
                - Para revisar divisiones, utiliza
                    reviewDivisionByZero.
                - Para generar tests, primero lee el archivo
                    con readJavaFile.
                - Después utiliza generateTests, pasando el
                    nombre de la clase y su código fuente completo.
                - No inventes resultados de herramientas.
                - Indica claramente cuándo el código generado
                    todavía no ha sido ejecutado.
    """).build();
    }

    public String ask(String question){
        return this.chatClient.prompt()
        .user(question)
        .tools(codeReaderTool, codeReviewTool, testGeneratorTool)
        .call()
        .content();
    }
    

    //Flujo controlado por Java: orden obligatorio
    public String generateTests(String fileName){
        System.out.println("[ORCHESTRATOR] fileName recibido: [" + fileName + "]");
        String sourceCode = codeReaderTool.readJavaFile(fileName);



        if(sourceCode.startsWith("Error:") || sourceCode.startsWith("Acceso denegado:")){
            return "No se pudo leer el archivo:\n" + sourceCode;
        }

        String normalizedFileName = fileName.replace("\\", "/");

        int lastSlash = normalizedFileName.lastIndexOf('/');
        int lastDot = normalizedFileName.lastIndexOf('.');

        System.out.println("[DEBUG] fileName: " + fileName);
        System.out.println("[DEBUG] normalizedFileName: " + normalizedFileName);
        System.out.println("[DEBUG] lastSlash: " + lastSlash);
        System.out.println("[DEBUG] lastDot: " + lastDot);
        if (lastDot <= lastSlash + 1
                || !normalizedFileName.substring(lastDot).equals(".java")) {
            return "Nombre de archivo Java no válido: " + fileName;
        }

        String className = normalizedFileName.substring(
                lastSlash + 1,
                lastDot
        );

        String review = codeReviewTool.reviewDivisionByZero(sourceCode);

        String generatedTests = testGeneratorTool.generateTests(className, sourceCode);

        return """
                ANÁLISIS DEL ARCHIVO: %s

                ===== REVISIÓN DEL CÓDIGO =====

                %s

                ===== TESTS GENERADOS =====

                %s

                ===== ESTADO =====

                Los tests han sido generados, pero no ejecutados.
                No se ha comprobado todavía si compilan o pasan.
                """.formatted(fileName, review, generatedTests);
    }
}
