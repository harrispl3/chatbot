package com.sinichi.java_developer_agent.dto;

import jakarta.validation.constraints.NotBlank;

public record TestGeneratorRequest(
    @NotBlank(message = "El nombre del archivo no puede estar vacío.")
    String fileName
    ){ 
    
}
