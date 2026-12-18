package com.sinichi.java_developer_agent.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import com.sinichi.java_developer_agent.tools.CodeReaderTool;
import com.sinichi.java_developer_agent.tools.CodeReviewTool;
import com.sinichi.java_developer_agent.tools.JavaCodeExtractor;
import com.sinichi.java_developer_agent.tools.TestGeneratorTool;
import com.sinichi.java_developer_agent.tools.TestValidatorTool;

@Service 
public class AgentService {

    private final ChatClient chatClient;
    private final CodeReaderTool codeReaderTool;
    private final CodeReviewTool codeReviewTool;
    private final TestGeneratorTool testGeneratorTool;
    private final TestValidatorTool testValidatorTool;
    private final JavaCodeExtractor javaCodeExtractor;
    
    public AgentService(ChatClient.Builder builder, CodeReaderTool codeReaderTool, CodeReviewTool codeReviewTool,
        TestGeneratorTool testGeneratorTool, TestValidatorTool testValidatorTool, JavaCodeExtractor javaCodeExtractor){
        
        this.codeReaderTool = codeReaderTool;
        this.codeReviewTool = codeReviewTool;
        this.testGeneratorTool = testGeneratorTool;
        this.testValidatorTool = testValidatorTool;
        this.javaCodeExtractor = javaCodeExtractor;
        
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

        long startGeneration = System.nanoTime();

        String rawTests = testGeneratorTool.generateTests(className, sourceCode);
        String generatedTests = javaCodeExtractor.extract(rawTests);
        System.out.println("[TIEMPO] Generación: "
                + (System.nanoTime() - startGeneration) / 1_000_000_000 + " s");

        
        long startValidation = System.nanoTime();
        TestValidatorTool.ValidationResult validation =
                testValidatorTool.validate(className, sourceCode, generatedTests);
        System.out.println("[TIEMPO] Validación (Maven): "
                + (System.nanoTime() - startValidation) / 1_000_000_000 + " s");

        System.out.println("[DEBUG] Validation executed: " + validation.executed());
        System.out.println("[DEBUG] Validation success: " + validation.success());
        System.out.println("[DEBUG] Validation output:\n" + validation.output());

        // Si no se ha ejecutado Maven, no intentamos corregir.
        if (!validation.executed()) {
            return """
                TESTS GENERADOS

                %s

                VALIDACIÓN NO EJECUTADA

                %s
                """.formatted(generatedTests, validation.output());
}

        // Máximo 3 correcciones automáticas.
        int attempts = 0;

        while (!validation.success() && attempts < 3) {

            attempts++;

            System.out.println(
                    "[ORCHESTRATOR] Intento de corrección: " + attempts
            );

            System.out.println("[ORCHESTRATOR] Correcciones realizadas: " + attempts);
            System.out.println("[ORCHESTRATOR] Validación final: " + validation.success());
            long startCorrection = System.nanoTime();
            String rawCorrectedTests = testGeneratorTool.correctTests(className, sourceCode, generatedTests, validation.output());
            System.out.println("[TIEMPO] Corrección " + attempts + ": " + (System.nanoTime() - startCorrection) / 1_000_000_000 + " s");
            generatedTests = javaCodeExtractor.extract(rawCorrectedTests);

            validation = testValidatorTool.validate(
                    className,
                    sourceCode,
                    generatedTests
            );

            if (!validation.executed()) {
                break;
            }
        }

        return """
            ANÁLISIS DEL ARCHIVO: %s

            ===== REVISIÓN DEL CÓDIGO =====
            %s

            ===== TESTS GENERADOS =====
            %s

            ===== VALIDACIÓN =====
            Tests ejecutados: %s
            Resultado: %s
            Correcciones realizadas: %d

            ===== SALIDA DE VALIDACIÓN =====
            %s
            """.formatted(
                fileName,
                review,
                generatedTests,
                validation.executed() ? "Sí" : "No",
                validation.success() ? "CORRECTO" : "NO VALIDADO",
                attempts,
                validation.output()
        );
    }
}
