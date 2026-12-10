package com.sinichi.java_developer_agent.dto;

import jakarta.validation.constraints.NotBlank;

public record AgentRequest(@NotBlank(message = "La pregunta no puede estar vacía") String question) {

}
