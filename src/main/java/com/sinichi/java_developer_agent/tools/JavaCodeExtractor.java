package com.sinichi.java_developer_agent.tools;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

@Component
public class JavaCodeExtractor {

    private static final Pattern CODE_BLOCK =
            Pattern.compile("(?s)```(?:java)?\\s*(.*?)```");

    public String extract(String response) {
        if (response == null || response.isBlank()) {
            return "";
        }

        Matcher matcher = CODE_BLOCK.matcher(response);

        if (matcher.find()) {
            return matcher.group(1).trim();
        }

        return response.trim();
    }
}