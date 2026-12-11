package com.sinichi.java_developer_agent.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component 
public class CodeReaderTool {
    
    private static final Path WORKSPACE = Path.of("workspace").toAbsolutePath().normalize();

    @Tool(description = """
            Lee el contenido de un archivo Java del workspace.
            Utiliza esta herramienta cuando el usuario solicite
            analizar, revisar o explicar un archivo Java.
            Solo admite archivos .java.
            """) 
    public String readJavaFile(@ToolParam(description = "Ruta relativa del archivo Java dentro de workspace")
            String filePath){

                System.out.println("[TOOL] CodeReaderTool ejecutada");

                try{

                    Files.createDirectories(WORKSPACE);
                    Path realWorkspace = WORKSPACE.toRealPath();

                    Path file = realWorkspace.resolve(filePath).normalize();

                    if(!file.startsWith(realWorkspace)){
                        return "Acceso denegado: el archivo está fuera del workspace";
                    }

                    if(!file.toString().endsWith(".java")){
                        return "Error: solo se permiten archivos .java";
                    }

                    if(!Files.isRegularFile(file)){
                        return "Error: el archivo no existe";
                    }

                    Path realFile = file.toRealPath();

                    if(!realFile.startsWith(realWorkspace)){
                        return "Acceso denegado: el archivo está fuera del workspace";
                    }

                    if(Files.size(realFile) > 100_000){
                        return "Error: el archivo supera el límite de 100 KB.";
                    }

                    return Files.readString(realFile, StandardCharsets.UTF_8);

                } catch (IOException e){
                    return "Error leyendo el archivo: " + e.getMessage();
                }
            }
}
