package com.sinichi.java_developer_agent.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import com.sinichi.java_developer_agent.tools.CodeReaderTool;
import com.sinichi.java_developer_agent.tools.CodeReviewTool;

@Service 
public class AgentService {

    private final ChatClient chatClient;
    private final CodeReaderTool codeReaderTool;
    private final CodeReviewTool codeReviewTool;
    
    public AgentService(ChatClient.Builder builder, CodeReaderTool codeReaderTool, CodeReviewTool codeReviewTool){
        
        this.codeReaderTool = codeReaderTool;
        this.codeReviewTool = codeReviewTool;
        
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
            - Después de leer el código, utiliza
                reviewDivisionByZero para comprobar
                las operaciones de división.
            - Distingue los resultados de las herramientas
                de tus propias conclusiones.
            - No afirmes que el código es seguro basándote
                únicamente en estas comprobaciones.
    """).build();
    }

    public String ask(String question){
        return this.chatClient.prompt()
        .user(question)
        .tools(codeReaderTool, codeReviewTool)
        .call()
        .content();
    }
    
}
