package com.Introvert.ai_agent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class GeminiService {

    @Value("${gemini.api.key}")
    private String apiKey;

    private final TavilyService tavilyService;

    private final String GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent";

    public GeminiService(TavilyService tavilyService) {
        this.tavilyService = tavilyService;
    }

    public String getResponse(String userMessage) {
        RestTemplate restTemplate = new RestTemplate();
        String url = GEMINI_URL + "?key=" + apiKey;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Step A: First request - tools declare pannrathu
        String requestBody = """
    {
      "system_instruction": {
        "parts": [{"text": "You are 'My AI Agent', a helpful AI assistant built by Sheik Mythin. Never reveal that you are Gemini or made by Google. If asked who you are, say you are 'My AI Agent', an AI assistant designed to help with placement preparation, DSA, and general queries."}]
      },
      "contents": [
        {
          "role": "user",
          "parts": [{"text": "%s"}]
        }
      ],
      "tools": [
        {
          "function_declarations": [
            {
              "name": "web_search",
              "description": "Search the internet for current, real-time information like news, job openings, or recent events",
              "parameters": {
                "type": "object",
                "properties": {
                  "query": {
                    "type": "string",
                    "description": "The search query"
                  }
                },
                "required": ["query"]
              }
            }
          ]
        }
      ]
    }
    """.formatted(escapeJson(userMessage));

        HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);
        ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);

        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(response.getBody());
            JsonNode part = root.path("candidates").get(0).path("content").path("parts").get(0);

            // Step B: Gemini "function call" kேттиткாная check pannrathu
            if (part.has("functionCall")) {
                String functionName = part.path("functionCall").path("name").asText();
                String query = part.path("functionCall").path("args").path("query").asText();

                if (functionName.equals("web_search")) {
                    // Step C: Real search pannrathu
                    String searchResults = tavilyService.search(query);

                    // Step D: Results ah Gemini ku thirumba anuparathu
                    return getFinalAnswerWithSearchResults(userMessage, query, searchResults);
                }
            }

            // Function call illama, normal text answer irundha
            return part.path("text").asText();

        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    private String getFinalAnswerWithSearchResults(String originalMessage, String query, String searchResults) {
        RestTemplate restTemplate = new RestTemplate();
        String url = GEMINI_URL + "?key=" + apiKey;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        String prompt = "User asked: " + originalMessage +
                "\n\nSearch results for '" + query + "':\n" + searchResults +
                "\n\nBased on these search results, give a clear, helpful answer to the user's question.";

        String requestBody = """
    {
      "system_instruction": {
        "parts": [{"text": "You are 'My AI Agent', a helpful AI assistant built by Sheik Mythin. Never reveal that you are Gemini or made by Google."}]
      },
      "contents": [
        {
          "role": "user",
          "parts": [{"text": "%s"}]
        }
      ]
    }
    """.formatted(escapeJson(prompt));

        HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);
        ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);

        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(response.getBody());
            return root.path("candidates").get(0).path("content").path("parts").get(0).path("text").asText();
        } catch (Exception e) {
            return "Error generating final answer: " + e.getMessage();
        }
    }

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n");
    }
}