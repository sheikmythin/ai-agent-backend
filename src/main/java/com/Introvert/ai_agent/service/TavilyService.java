package com.Introvert.ai_agent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class TavilyService {

    @Value("${tavily.api.key}")
    private String tavilyApiKey;

    private final String TAVILY_URL = "https://api.tavily.com/search";

    public String search(String query) {
        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        String requestBody = """
            {
              "api_key": "%s",
              "query": "%s",
              "max_results": 3
            }
            """.formatted(tavilyApiKey, query);

        HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(TAVILY_URL, entity, String.class);

        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(response.getBody());
            JsonNode results = root.path("results");

            StringBuilder summary = new StringBuilder();
            for (JsonNode result : results) {
                summary.append(result.path("title").asText())
                        .append(": ")
                        .append(result.path("content").asText())
                        .append("\n\n");
            }
            return summary.toString();
        } catch (Exception e) {
            return "Search failed: " + e.getMessage();
        }
    }
}