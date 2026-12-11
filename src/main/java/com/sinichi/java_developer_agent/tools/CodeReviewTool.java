package com.sinichi.java_developer_agent.tools;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component 
public class CodeReviewTool {


    private static final Pattern DIVISION_PATTERN = Pattern.compile("\\breturn\\s+[^;]*?/\\s*([a-zA-Z_$][\\w$]*)\\s*;");


    @Tool(description = """
            Analiza un fragmento de código Java buscando operaciones
            de división en instrucciones return y comprobaciones
            textuales del divisor contra cero.
            Recibe el código fuente completo como parámetro.
            """)
    public String reviewDivisionByZero(
            @ToolParam(description = "Código fuente Java completo")
            String sourceCode) {
        System.out.println("[TOOL] CodeReviewerTool ejecutada");
        StringBuilder report = new StringBuilder();

        String[] lines = sourceCode.split("\\R");
        boolean found = false;

        for (int i = 0; i < lines.length; i++) {

            Matcher matcher = DIVISION_PATTERN.matcher(lines[i]);

            if (matcher.find()) {

                found = true;
                String divisor = matcher.group(1);

                Pattern zeroCheck = Pattern.compile(
                        "\\bif\\s*\\(\\s*(?:" +
                        Pattern.quote(divisor) + "\\s*==\\s*0|"+
                        "0\\s*==\\s*" + Pattern.quote(divisor) +
                        ")\\s*\\)"
                );

                boolean hasCheck = zeroCheck.matcher(sourceCode).find();

                report.append("Línea ")
                        .append(i + 1)
                        .append(": ")
                        .append(lines[i].trim())
                        .append("\n");

                if (hasCheck) {
                    report.append("Se detecta una comprobación textual ")
                            .append("del divisor contra cero.\n");
                } else {
                    report.append("POSIBLE RIESGO: no se detecta una ")
                            .append("comprobación textual del divisor ")
                            .append(divisor)
                            .append(" contra cero.\n");
                }
            }
        }

        if (!found) {
            return "No se han encontrado instrucciones return " +
                   "con operaciones de división.";
        }

        report.append("""
                
                NOTA: esta comprobación es heurística.
                No sustituye a un analizador estático ni garantiza
                la ausencia de errores.
                """);

        return report.toString();
    }



}
