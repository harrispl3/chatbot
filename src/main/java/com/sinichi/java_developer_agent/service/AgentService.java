package com.sinichi.java_developer_agent.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import com.sinichi.java_developer_agent.tools.CodeReaderTool;

@Service 
public class AgentService {

    private final ChatClient chatClient;
    private final CodeReaderTool codeReaderTool;
    
    public AgentService(ChatClient.Builder builder, CodeReaderTool codeReaderTool){
        
        this.codeReaderTool = codeReaderTool;
        
        this.chatClient = builder.defaultSystem("""
            Eres Java Developer Agent.
            Especialista en Java 21 y Spring Boot.

            Analiza el código con rigor.
            No inventes errores ni contenido de archivos.

            REGLAS PARA LEER ARCHIVOS:
            - Utiliza readJavaFile cuando necesites leer código.
            - Los archivos están dentro del directorio workspace.
            - El parámetro filePath debe contener únicamente
            el nombre del archivo, por ejemplo: Calculadora.java.
            - Nunca inventes rutas como src/main/java.
            - Nunca añadas workspace/ al parámetro filePath.
            - Si no puedes leer el archivo, informa del error.
    """).build();
    }

    public String ask(String question){
        return this.chatClient.prompt()
        .user(question)
        .tools(codeReaderTool)
        .call()
        .content();
    }
    
}
