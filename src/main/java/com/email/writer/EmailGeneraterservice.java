package com.email.writer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

@Service
public class EmailGeneraterservice {

    private final WebClient webClient;
    private final String apiKey;

    public EmailGeneraterservice(WebClient.Builder webClientBuilder,
                                 @Value("${gemini.api.url}") String baseUrl,
                                 @Value("${gemini.api.key}") String geminiApiKey) {

        this.webClient = webClientBuilder
                .baseUrl(baseUrl)
                .build();

        this.apiKey = geminiApiKey;

        // ⚠️ DO NOT print API key in production
        System.out.println("Base URL: " + baseUrl);
    }

    public String generateEmailReply(EmailRequest emailRequest) {

        String prompt = buildPrompt(emailRequest);

        String requestBody = String.format("""
                {
                  "contents": [
                    {
                      "parts": [
                        {
                          "text": "%s"
                        }
                      ]
                    }
                  ]
                }
                """, prompt);

        int retries = 3;
        int delay = 2000;

        for (int i = 0; i < retries; i++) {
            try {

                String response = webClient.post()
                        .uri("/v1beta/models/gemini-2.5-flash:generateContent")
                        .header("x-goog-api-key", apiKey)
                        .header("Content-Type", "application/json")
                        .bodyValue(requestBody)
                        .retrieve()
                        .bodyToMono(String.class)
                        .block();

                return extractResponseContent(response);

            } catch (Exception e) {

                System.out.println("Gemini API Error: " + e.getMessage());

                // ✅ Handle rate limit (429)
                if (e.getMessage() != null && e.getMessage().contains("429")) {

                    System.out.println("Rate limit hit. Retrying...");

                    try {
                        Thread.sleep(delay);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }

                    delay *= 2; // exponential backoff
                } else {
                    break;
                }
            }
        }

        // ✅ fallback response (so app never crashes)
        return "Hello,\n\nThank you for your email. I will respond to you shortly.\n\nBest regards,\nAI Assistant";
    }

    private String extractResponseContent(String response) {

        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(response);

            JsonNode candidates = root.path("candidates");

            if (candidates.isMissingNode() || candidates.size() == 0) {
                return "No response generated from Gemini.";
            }

            return candidates.get(0)
                    .path("content")
                    .path("parts")
                    .get(0)
                    .path("text")
                    .asText();

        } catch (Exception e) {
            e.printStackTrace();
            return "Error parsing Gemini response.";
        }
    }

    private String buildPrompt(EmailRequest emailRequest) {

        StringBuilder prompt = new StringBuilder();

        prompt.append("Generate a professional email reply for the following email.\n");

        if (emailRequest.getTone() != null && !emailRequest.getTone().isEmpty()) {
            prompt.append("Use a ").append(emailRequest.getTone()).append(" tone.\n");
        }

        prompt.append("Original Email:\n");
        prompt.append(emailRequest.getEmailContent());

        return prompt.toString();
    }
}