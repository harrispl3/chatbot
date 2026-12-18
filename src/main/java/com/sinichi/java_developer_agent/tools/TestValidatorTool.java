package com.sinichi.java_developer_agent.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class TestValidatorTool {
    

    private static final Path WORKSPACE = Path.of("agent-validation").toAbsolutePath().normalize();

    private static final Pattern PACKAGE_PATTERN = Pattern.compile("(?m)^\\s*package\\s+([\\w.]+)\\s*;");

    private static final Pattern TEST_IMPORT_PATTERN = Pattern.compile(
        "(?m)^\\s*import\\s+org\\.junit\\.jupiter\\.api\\.(?:Test|\\*)\\s*;");

    private static final long TIMEOUT_SECONDS = 60;

    private final boolean executionEnabled;

    public TestValidatorTool(
        @Value("${agent.tests.execution.enabled:true}") boolean executionEnabled
    ) {
        this.executionEnabled = executionEnabled;
    }

    public ValidationResult validate(String className, String sourceCode, String generatedTests) {
        try {
            if(!className.matches("[A-Za-z_$][\\w$]*")){
                return new ValidationResult(false, false, "Nombre de clase no válido."); 
            }

            String testCode = removeMarkdownFences(generatedTests);
            if (needsTestImport(testCode)) {
                testCode = addTestImport(testCode);
                System.out.println("[VALIDATOR] Se ha añadido el import de @Test");
            }

            String testClassName = className + "Test";
            
            if(!testCode.contains("class " + testClassName)){
                return new ValidationResult(false, false, "El código generado no contiene la clase");
            }

            String sourcePackage = extractPackage(sourceCode);
            String testPackage = extractPackage(testCode);

            if (!sourcePackage.equals(testPackage)) {
                return new ValidationResult(false, false,
                        "El package de los tests no coincide con el código original."
                                + "\nOriginal: " + sourcePackage
                                + "\nTests: " + testPackage);
            }

            Path sourceDirectory = getPackageDirectory(
                    WORKSPACE.resolve("src/main/java"), sourcePackage);

            Path testDirectory = getPackageDirectory(
                    WORKSPACE.resolve("src/test/java"), testPackage);

            Files.createDirectories(sourceDirectory);
            Files.createDirectories(testDirectory);

            System.out.println("[VALIDATOR] WORKSPACE: " + WORKSPACE);
            System.out.println("[VALIDATOR] TEST DIRECTORY: " + testDirectory);
            System.out.println("[VALIDATOR] TEST FILE: " + testClassName + ".java");
            System.out.println("[VALIDATOR] GENERATED TESTS:\n" + testCode);

            Files.writeString(
                    sourceDirectory.resolve(className + ".java"),
                    sourceCode,
                    StandardCharsets.UTF_8);

            Files.writeString(
                    testDirectory.resolve(testClassName + ".java"),
                    testCode,
                    StandardCharsets.UTF_8);

            System.out.println("[VALIDATOR] FILE WRITTEN: "
                + testDirectory.resolve(testClassName + ".java"));

            System.out.println("[VALIDATOR] FILE CONTENTS:\n"
                + Files.readString(testDirectory.resolve(testClassName + ".java")));

            if (!executionEnabled) {
                return new ValidationResult(false, false,
                        "Los archivos se han preparado correctamente, "
                                + "pero la ejecución de tests está desactivada.");
            }

            Path logFile = WORKSPACE.resolve("validation.log");

            ProcessBuilder processBuilder = new ProcessBuilder(
                    "mvn",
                    "-B",
                    "-Dstyle.color=never",
                    "-Dtest=" + testClassName,
                    "test"
            );

            processBuilder.directory(WORKSPACE.toFile());
            processBuilder.redirectErrorStream(true);
            processBuilder.redirectOutput(logFile.toFile());

            System.out.println("[VALIDATOR] Ejecutando Maven...");
            System.out.println("[VALIDATOR] Log: " + logFile);

            Process process = processBuilder.start();

            boolean finished = process.waitFor(
                    TIMEOUT_SECONDS, TimeUnit.SECONDS);

            if (!finished) {
                process.destroyForcibly();

                return new ValidationResult(true, false,
                        "Tiempo máximo de ejecución superado ("
                                + TIMEOUT_SECONDS + " segundos).");
            }

            String output = Files.readString(logFile, StandardCharsets.UTF_8);

            System.out.println("[VALIDATOR] Exit code: " + process.exitValue());

            return new ValidationResult(
                    true,
                    process.exitValue() == 0,
                    output);

        } catch (IOException e) {
            return new ValidationResult(false, false,
                    "Error preparando o ejecutando los tests: " + e.getMessage());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            return new ValidationResult(false, false,
                    "La ejecución fue interrumpida.");
        }
    }




    private String extractPackage(String code) {
        Matcher matcher = PACKAGE_PATTERN.matcher(code);

        return matcher.find() ? matcher.group(1) : "";
    }

    private boolean needsTestImport(String testCode) {
        boolean usesTestAnnotation = testCode.contains("@Test");
        boolean hasTestImport = TEST_IMPORT_PATTERN.matcher(testCode).find();

        return usesTestAnnotation && !hasTestImport;
    }

    private Path getPackageDirectory(Path baseDirectory, String packageName) {
        if (packageName.isBlank()) {
            return baseDirectory;
        }

        return baseDirectory.resolve(packageName.replace('.', '/')).normalize();
    }
    
    private String removeMarkdownFences(String code) {
        return code.replaceAll("(?s)^\\s*```(?:java)?\\s*", "")
                .replaceAll("\\s*```\\s*$", "")
                .trim();
    }

    private String addTestImport(String testCode) {
        String importLine = "import org.junit.jupiter.api.Test;";

        Matcher packageMatcher = PACKAGE_PATTERN.matcher(testCode);

        if (packageMatcher.find()) {
            int endOfPackage = packageMatcher.end();

            return testCode.substring(0, endOfPackage)
                    + "\n\n" + importLine
                    + testCode.substring(endOfPackage);
        }

        return importLine + "\n\n" + testCode;
    }

    
    public record ValidationResult(
        boolean executed,
        boolean success,
        String output) {
    }



}


