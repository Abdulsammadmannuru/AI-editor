package com.Ai_code_editor.collab.service;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class GeminiService {

    private static final Logger logger = LoggerFactory.getLogger(GeminiService.class);

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    private final OkHttpClient client = new OkHttpClient();
    private final Gson gson = new Gson();

    public List<String> getCompletions(String codeContext, int cursorPosition) {
        // Check if API key is set before proceeding
        if (apiKey == null || apiKey.isEmpty() || apiKey.contains("your-default-key")) {
            logger.error("Gemini API key is not configured properly in application.properties or environment variable!");
            return new ArrayList<>();
        }
        
        try {
            // Build the prompt
            String prompt = buildPrompt(codeContext, cursorPosition);
            logger.debug("Prompt built: {}", prompt);
            
            // Create request body with generation configuration
            JsonObject requestBody = buildRequestBody(prompt);
            logger.debug("Sending request body: {}", requestBody.toString());
            
            // Make API call
            Request request = new Request.Builder()
                    .url(apiUrl + "?key=" + apiKey)
                    .post(RequestBody.create(
                            requestBody.toString(),
                            MediaType.parse("application/json")))
                    .build();

            try (Response response = client.newCall(request).execute()) {
                String responseBody = response.body().string();
                logger.debug("Gemini API Response Status: {}", response.code());
                logger.debug("Gemini API Response Body: {}", responseBody);
                
                if (!response.isSuccessful()) {
                    logger.error("Gemini API call failed. Status: {}, Body: {}", response.code(), responseBody);
                    return new ArrayList<>();
                }

                return parseGeminiResponse(responseBody);
            }
        } catch (Exception e) {
            logger.error("Error during Gemini API call or processing.", e);
            return new ArrayList<>();
        }
    }
    
    private JsonObject buildRequestBody(String prompt) {
        JsonObject requestBody = new JsonObject();
        
        JsonArray contents = new JsonArray();
        JsonObject content = new JsonObject();
        JsonArray parts = new JsonArray();
        JsonObject part = new JsonObject();
        part.addProperty("text", prompt);
        parts.add(part);
        content.add("parts", parts);
        contents.add(content);
        requestBody.add("contents", contents);

        // FIXED: Increased maxOutputTokens to prevent truncation
        JsonObject generationConfig = new JsonObject();
        generationConfig.addProperty("temperature", 0.3); // Lower for more focused completions
        generationConfig.addProperty("maxOutputTokens", 512); // INCREASED from 128
        generationConfig.addProperty("topP", 0.8);
        generationConfig.addProperty("topK", 10);
        requestBody.add("generationConfig", generationConfig);

        return requestBody;
    }

    private String buildPrompt(String codeContext, int cursorPosition) {
        String beforeCursor = codeContext.substring(0, Math.min(cursorPosition, codeContext.length()));
        String afterCursor = codeContext.substring(Math.min(cursorPosition, codeContext.length()));

        return String.format(
            "You are a code completion assistant. Complete the code at the cursor position.\n" +
            "Provide 3-5 SHORT completion suggestions, each on a new line.\n" +
            "Output ONLY the code to insert, NO explanations, NO markdown, NO code blocks.\n\n" +
            "Code before cursor:\n%s\n\n" +
            "Code after cursor:\n%s\n\n" +
            "Completions:",
            beforeCursor, afterCursor
        );
    }

    private List<String> parseGeminiResponse(String responseBody) {
        List<String> completions = new ArrayList<>();
        
        try {
            JsonObject jsonResponse = gson.fromJson(responseBody, JsonObject.class);
            
            // FIXED: Added null/existence checks at each level
            if (!jsonResponse.has("candidates")) {
                logger.warn("No candidates in response");
                return completions;
            }
            
            JsonArray candidates = jsonResponse.getAsJsonArray("candidates");
            if (candidates == null || candidates.size() == 0) {
                logger.warn("Empty candidates array");
                return completions;
            }

            JsonObject candidate = candidates.get(0).getAsJsonObject();
            
            // Check finish reason
            if (candidate.has("finishReason")) {
                String finishReason = candidate.get("finishReason").getAsString();
                logger.debug("Finish reason: {}", finishReason);
                
                if ("MAX_TOKENS".equals(finishReason)) {
                    logger.warn("Response truncated due to MAX_TOKENS");
                }
            }
            
            // FIXED: Check if content exists before accessing
            if (!candidate.has("content")) {
                logger.warn("No content in candidate");
                return completions;
            }
            
            JsonObject content = candidate.getAsJsonObject("content");
            
            // FIXED: Check if parts exists before accessing (THIS WAS CAUSING THE ERROR)
            if (!content.has("parts")) {
                logger.warn("No parts in content - possibly thinking mode consumed all tokens");
                return completions;
            }
            
            JsonArray parts = content.getAsJsonArray("parts");
            if (parts == null || parts.size() == 0) {
                logger.warn("Empty parts array");
                return completions;
            }

            JsonObject firstPart = parts.get(0).getAsJsonObject();
            
            // FIXED: Check if text exists
            if (!firstPart.has("text")) {
                logger.warn("No text in first part");
                return completions;
            }
            
            String text = firstPart.get("text").getAsString();
            logger.info("Raw Text from Gemini:\n{}", text);

            // Remove ALL markdown fences
            text = text.replaceAll("```[\\s\\S]*?\\n", "").replaceAll("```", "");
            
            // Split by newlines and clean up
            String[] suggestions = text.split("\n");
            for (String suggestion : suggestions) {
                String cleaned = suggestion.trim()
                        .replaceAll("^[0-9]+\\.\\s*", "")  // Remove numbering
                        .replaceAll("^[*-]\\s*", "")       // Remove bullets
                        .trim();
                        
                if (!cleaned.isEmpty() && 
                    !cleaned.startsWith("Here") && 
                    !cleaned.startsWith("Completion")) {
                    completions.add(cleaned);
                    if (completions.size() >= 5) break;
                }
            }
            
            logger.info("Parsed {} completions successfully.", completions.size());

        } catch (Exception e) {
            logger.error("Error parsing Gemini response body.", e);
        }
        
        return completions;
    }
}