package com.sinichi.java_developer_agent.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service 
public class AgentService {

    private final ChatClient chatClient;
    
    public AgentService(ChatClient.Builder builder){
        this.chatClient = builder.defaultSystem("""
                    Eres Java Developer Agent.

                    Eres un asistente especializado
                    en Java 21 y Spring Boot.

                    Tus responsabilidades son:

                    - Analizar código Java.
                    - Explicar conceptos técnicos.
                    - Detectar posibles errores.
                    - Proponer mejoras.
                    - Aplicar buenas prácticas.

                    Reglas:

                    - No inventes errores.
                    - Justifica tus recomendaciones.
                    - Prioriza soluciones sencillas.
                    - Utiliza ejemplos Java cuando sea útil.
                    - Explica los posibles inconvenientes.
                    """).build();
    }

    public String ask(String question){
        return this.chatClient.prompt()
        .user(question)
        .call()
        .content();
    }
    
}
