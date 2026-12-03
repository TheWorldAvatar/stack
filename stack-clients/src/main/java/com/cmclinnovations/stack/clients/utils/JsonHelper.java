package com.cmclinnovations.stack.clients.utils;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.cmclinnovations.stack.clients.core.StackClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;

public class JsonHelper {

    private JsonHelper() {
    }

    public static final ObjectMapper getMapper() {
        return JsonMapper.builder().findAndAddModules().build();
    }

    public static final String handleFileValues(String value) {
        if (null != value && value.startsWith("@")) {
            Path file = Path.of(value.substring(1)
                    .replaceFirst("^/inputs/", StackClient.STACK_INPUTS_DIR.toString().replace("\\", "/") + "/"))
                    .toAbsolutePath();
            try {
                value = Files.readString(file);
            } catch (IOException ex) {
                throw new RuntimeException("Failed to read file '" + file + "'.", ex);
            }
        }
        return value;
    }

    /**
     * Parses a JSON file into a JSON object.
     * 
     * @param file Path to the file.
     */
    public static final JsonNode readFile(String file) {
        try {
            return getMapper().readTree(new File(file));
        } catch (MalformedURLException ex) {
            throw new IllegalArgumentException("Invalid file path: " + file, ex);
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to read file: " + file, ex);
        }
    }
}
