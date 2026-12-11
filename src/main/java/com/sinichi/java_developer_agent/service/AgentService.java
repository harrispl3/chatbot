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
    
}
