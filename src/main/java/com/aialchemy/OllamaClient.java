package com.aialchemy;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OllamaClient {
    private static final String OLLAMA_URL = "http://localhost:11434/api/generate";
    private static final String MODEL = "llama3.2:3b";
    private static final int TIMEOUT_SECONDS = 30;
    private static final int MAX_RETRIES = 2;
    private static final Pattern ITEM_ID_PATTERN = Pattern.compile("minecraft:[a-z0-9_]+");
    
    private final HttpClient client;
    private final Gson gson;
    private final ItemRegistry registry;
    
    public OllamaClient(ItemRegistry registry) {
        this.client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
        this.gson = new Gson();
        this.registry = registry;
    }
    
    public String combineWithRetry(String itemA, String itemB) {
        for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
            try {
                String result = combine(itemA, itemB, attempt > 0);
                if (result != null && ItemCombiner.isValidItem(result)) {
                    return result;
                }
                AiAlchemyMod.LOGGER.warn("Invalid result on attempt {}: {}", attempt + 1, result);
            } catch (Exception e) {
                AiAlchemyMod.LOGGER.error("Attempt {} failed", attempt + 1, e);
            }
        }
        return null; // All retries failed
    }
    
    private String combine(String itemA, String itemB, boolean isRetry) throws Exception {
        String prompt = buildPrompt(itemA, itemB, isRetry);
        String response = callOllama(prompt);
        return parseResponse(response);
    }
    
    private String buildPrompt(String itemA, String itemB, boolean isRetry) {
        int maxTier = registry.getMaxTier(itemA, itemB);
        List<String> allowedItems = registry.getItemsUpToTier(maxTier);
        
        // Sample items to keep prompt reasonable (LLMs have context limits)
        List<String> sampleItems = allowedItems.size() > 200 
            ? allowedItems.subList(0, 200) 
            : allowedItems;
        
        String itemList = String.join(", ", sampleItems);
        
        String retryWarning = isRetry 
            ? "\n⚠️ PREVIOUS ANSWER WAS INVALID. You MUST return a valid minecraft item ID from the list above.\n"
            : "";
        
        return String.format("""
            You are a Minecraft crafting oracle.
            
            Combine these items logically:
            - %s
            - %s
            %s
            ALLOWED OUTPUTS (choose ONE from this list):
            %s
            
            Rules:
            1. Output ONLY one item ID in format: minecraft:item_name
            2. NO explanation, NO extra text
            3. Be creative but logical
            4. Result should make sense from the inputs
            
            Your answer (just the ID):""", 
            itemA, itemB, retryWarning, itemList);
    }
    
    private String callOllama(String prompt) throws Exception {
        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("model", MODEL);
        requestBody.addProperty("prompt", prompt);
        requestBody.addProperty("stream", false);
        requestBody.addProperty("temperature", 0.4);
        requestBody.addProperty("top_p", 0.9);
        
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(OLLAMA_URL))
            .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(requestBody)))
            .build();
        
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        
        if (response.statusCode() != 200) {
            throw new RuntimeException("Ollama returned status: " + response.statusCode());
        }
        
        return response.body();
    }
    
    private String parseResponse(String json) {
        try {
            JsonObject obj = gson.fromJson(json, JsonObject.class);
            String response = obj.get("response").getAsString().trim().toLowerCase();
            
            Matcher matcher = ITEM_ID_PATTERN.matcher(response);
            if (matcher.find()) {
                return matcher.group();
            }
            
            return null;
        } catch (Exception e) {
            AiAlchemyMod.LOGGER.error("Failed to parse response", e);
            return null;
        }
    }
}