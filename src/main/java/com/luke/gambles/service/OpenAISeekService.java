package com.luke.gambles.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;

import java.net.URL;
import java.util.*;

@Service
public class OpenAISeekService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public OpenAISeekService() {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    public int analyzeWithGemini(String apiResponse, String userPrompt, String geminiApiKey) {
        final int MAX_API_RESPONSE_LENGTH = 3000;

        try {
            System.out.println("Original API Response Länge: " + apiResponse.length());
            System.out.println("User Prompt: " + userPrompt);


            String truncatedApiResponse;
            if (apiResponse.length() > MAX_API_RESPONSE_LENGTH) {
                truncatedApiResponse = apiResponse.substring(0, MAX_API_RESPONSE_LENGTH) +
                        "... [Response gekürzt auf " + MAX_API_RESPONSE_LENGTH + " Zeichen]";
                System.out.println("API Response wurde gekürzt auf: " + MAX_API_RESPONSE_LENGTH + " Zeichen");
            } else {
                truncatedApiResponse = apiResponse;
            }

            System.out.println("Verwendete API Response Länge: " + truncatedApiResponse.length());


            String model = "gemini-3-flash-preview";
            String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent?key=" + geminiApiKey;


            String prompt = """
            ROLLE: Du bist ein striktes Analysetool.
            
            AUFGABE: Analysiere diese API-Antwort im Kontext der Benutzeraussage und gib NUR eine Zahl zurück.
            
            ANTWORTMÖGLICHKEITEN:
            - 1 wenn die API-Antwort die Benutzeraussage BESTÄTIGT/ZUSTIMMT
            - 2 wenn die API-Antwort die Benutzeraussage WIDERLEGT/ABLEHNT
            - 3 wenn die API-Antwort KEINE  ENTSCHEIDUNG ermöglicht
            
            REGELN:
            1. Antworte NUR mit der Zahl (1, 2 oder 3)
            2. Keine Erklärungen, kein zusätzlicher Text
            3. Wenn unklar, gib 3 zurück
            
            DATEN ZUR ANALYSE:
            API-ANTWORT: """ + truncatedApiResponse + """
            
            BENUTZERAUSSAGE: """ + userPrompt + """
            
            DEINE ANTWORT (nur Zahl):""";


            Map<String, Object> requestBody = new HashMap<>();


            List<Map<String, Object>> contents = new ArrayList<>();
            Map<String, Object> content = new HashMap<>();


            List<Map<String, String>> parts = new ArrayList<>();
            parts.add(Map.of("text", prompt));

            content.put("parts", parts);
            contents.add(content);

            requestBody.put("contents", contents);


            Map<String, Object> generationConfig = new HashMap<>();
            generationConfig.put("maxOutputTokens", 10);
            generationConfig.put("temperature", 0.1);
            generationConfig.put("topP", 0.95);
            generationConfig.put("topK", 40);

            requestBody.put("generationConfig", generationConfig);


            List<Map<String, String>> safetySettings = new ArrayList<>();
            safetySettings.add(Map.of(
                    "category", "HARM_CATEGORY_HARASSMENT",
                    "threshold", "BLOCK_NONE"
            ));
            safetySettings.add(Map.of(
                    "category", "HARM_CATEGORY_HATE_SPEECH",
                    "threshold", "BLOCK_NONE"
            ));
            safetySettings.add(Map.of(
                    "category", "HARM_CATEGORY_SEXUALLY_EXPLICIT",
                    "threshold", "BLOCK_NONE"
            ));
            safetySettings.add(Map.of(
                    "category", "HARM_CATEGORY_DANGEROUS_CONTENT",
                    "threshold", "BLOCK_NONE"
            ));

            requestBody.put("safetySettings", safetySettings);


            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);


            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);


            System.out.println("Rufe Gemini API auf...");
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, String.class);

            System.out.println("Gemini Response Status: " + response.getStatusCode());


            String responseBody = response.getBody();
            if (responseBody.length() > 500) {
                System.out.println("Gemini Response (gekürzt): " + responseBody.substring(0, 500) + "...");
            } else {
                System.out.println("Gemini Response: " + responseBody);
            }


            JsonNode root = objectMapper.readTree(responseBody);


            if (root.has("error")) {
                System.err.println("Gemini API Fehler: " + root.path("error").path("message").asText());
                return 3;
            }


            String aiResponse = root.path("candidates").get(0)
                    .path("content").path("parts").get(0)
                    .path("text").asText().trim();

            System.out.println("Gemini sagt: " + aiResponse);


            int result = extractNumberFromResponse(aiResponse);
            System.out.println("Extrahierte Zahl: " + result);

            return result;

        } catch (HttpClientErrorException e) {
            System.err.println("Gemini HTTP Fehler: " + e.getStatusCode());
            System.err.println("Fehlerdetails: " + e.getResponseBodyAsString());

            if (e.getStatusCode() == HttpStatus.UNAUTHORIZED ||
                    e.getStatusCode() == HttpStatus.FORBIDDEN) {
                System.err.println("Ungültiger Gemini API Key oder keine Berechtigung");
            } else if (e.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS) {
                System.err.println("Rate Limit erreicht (60 requests/minute kostenlos)");
            } else if (e.getStatusCode() == HttpStatus.BAD_REQUEST) {
                System.err.println("Ungültige Anfrage - möglicherweise zu langer Prompt");
            }

            return 3;

        } catch (JsonProcessingException e) {
            System.err.println("Fehler beim Parsen der Gemini Antwort: " + e.getMessage());
            return 3;

        } catch (Exception e) {
            System.err.println("Allgemeiner Fehler bei Gemini Analyse: " + e.getMessage());
            e.printStackTrace();
            return 3;
        }
    }

    private int extractNumberFromResponse(String response) {
        response = response.replaceAll("[^0-9]", ""); // Nur Zahlen behalten

        if (!response.isEmpty()) {
            int num = Integer.parseInt(response.substring(0, 1));
            if (num >= 1 && num <= 3) {
                return num;
            }
        }


        response = response.toLowerCase();
        if (response.contains("1") || response.contains("zustim") || response.contains("bestätig")) {
            return 1;
        } else if (response.contains("2") || response.contains("ablehn") || response.contains("widerleg")) {
            return 2;
        } else {
            return 3;
        }
    }


    public String callExternalApi(String apiUrl, String apiKey) {
        try {
            System.out.println("Rufe externe API auf: " + apiUrl);
            System.out.println("API Key: " + maskApiKey(apiKey));

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            if (apiKey != null && !apiKey.trim().isEmpty()) {
                applyApiKey(headers, apiUrl, apiKey);
            }


            applySpecialHeaders(headers, apiUrl);

            HttpEntity<String> entity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    apiUrl, HttpMethod.GET, entity, String.class);

            System.out.println("API Response Status: " + response.getStatusCode());
            return response.getBody();

        } catch (Exception e) {
            System.err.println("Fehler beim API-Aufruf: " + e.getMessage());
            return "{\"error\": \"" + e.getMessage() + "\"}";
        }
    }

    private void applyApiKey(HttpHeaders headers, String apiUrl, String apiKey) {
        String lowerUrl = apiUrl.toLowerCase();

        // 1. Standard HTTP Auth
        if (apiKey.startsWith("Bearer ")) {
            headers.set("Authorization", apiKey);
            System.out.println("Using Bearer Token authentication");
        }
        else if (apiKey.startsWith("Basic ")) {
            headers.set("Authorization", apiKey);
            System.out.println("Using Basic Auth authentication");
        }

        // 2. Query Parameter APIs (wie OpenWeatherMap)
        else if (lowerUrl.contains("openweathermap")) {
            if (!apiUrl.contains("appid=") && !apiUrl.contains("apiKey=")) {
                apiUrl += (apiUrl.contains("?") ? "&" : "?") + "appid=" + apiKey;
                System.out.println("Using OpenWeatherMap API key as query parameter");
            }
        }
        else if (lowerUrl.contains("newsapi.org")) {
            if (!apiUrl.contains("apiKey=") && !apiUrl.contains("apikey=")) {
                apiUrl += (apiUrl.contains("?") ? "&" : "?") + "apiKey=" + apiKey;
                System.out.println("Using NewsAPI key as query parameter");
            }
        }
        else if (lowerUrl.contains("exchangerate-api.com")) {
            // ExchangeRate-API benötigt kein Key im Free Tier
            System.out.println("ExchangeRate-API (no key needed for free tier)");
        }

        // 3. RapidAPI und ähnliche
        else if (lowerUrl.contains("rapidapi.com") || lowerUrl.contains("x-rapidapi")) {
            headers.set("X-RapidAPI-Key", apiKey);
            // Host automatisch aus URL extrahieren
            extractAndSetRapidAPIHost(headers, apiUrl);
            System.out.println("Using RapidAPI authentication");
        }

        // 4. CoinGecko, CoinMarketCap (krypto)
        else if (lowerUrl.contains("coingecko")) {
            if (apiKey != null && !apiKey.isEmpty()) {
                headers.set("x-cg-pro-api-key", apiKey);
                System.out.println("Using CoinGecko Pro API key");
            } else {
                System.out.println("CoinGecko Free API (no key needed)");
            }
        }
        else if (lowerUrl.contains("coinmarketcap")) {
            headers.set("X-CMC_PRO_API_KEY", apiKey);
            headers.set("Accept", "application/json");
            System.out.println("Using CoinMarketCap API authentication");
        }

        // 5. Alpha Vantage (Aktien)
        else if (lowerUrl.contains("alphavantage")) {
            if (!apiUrl.contains("apikey=")) {
                apiUrl += (apiUrl.contains("?") ? "&" : "?") + "apikey=" + apiKey;
                System.out.println("Using Alpha Vantage API key");
            }
        }

        // 6. GitHub, GitLab APIs
        else if (lowerUrl.contains("github.com") || lowerUrl.contains("api.github.com")) {
            if (!apiKey.startsWith("Bearer ")) {
                headers.set("Authorization", "Bearer " + apiKey);
            }
            headers.set("Accept", "application/vnd.github.v3+json");
            System.out.println("Using GitHub API authentication");
        }
        else if (lowerUrl.contains("gitlab.com")) {
            headers.set("Private-Token", apiKey);
            System.out.println("Using GitLab API authentication");
        }

        // 7. Twitter/X API v2
        else if (lowerUrl.contains("api.twitter.com") || lowerUrl.contains("api.x.com")) {
            if (!apiKey.startsWith("Bearer ")) {
                headers.set("Authorization", "Bearer " + apiKey);
            }
            System.out.println("Using Twitter/X API authentication");
        }

        // 8. Standard API Key im Header
        else {
            // Versuche verschiedene Standard-Header
            if (apiKey.length() == 32 || apiKey.length() == 64) {
                // Sieht aus wie ein hexadezimaler API Key
                headers.set("X-API-Key", apiKey);
            } else {
                // Allgemeiner Authorization Header
                headers.set("Authorization", "ApiKey " + apiKey);
            }
            System.out.println("Using standard API key authentication");
        }
    }

    private void extractAndSetRapidAPIHost(HttpHeaders headers, String apiUrl) {
        try {
            URL url = new URL(apiUrl);
            String host = url.getHost();
            if (host.contains("rapidapi.com")) {
                headers.set("X-RapidAPI-Host", host);
            }
        } catch (Exception e) {
            System.err.println("Could not extract RapidAPI host from URL: " + e.getMessage());
        }
    }

    private void applySpecialHeaders(HttpHeaders headers, String apiUrl) {
        String lowerUrl = apiUrl.toLowerCase();

        // User-Agent setzen (wichtig für manche APIs)
        headers.set("User-Agent", "Mozilla/5.0 (compatible; MyApp/1.0)");

        // Accept Header basierend auf API
        if (lowerUrl.contains("github.com")) {
            headers.set("Accept", "application/vnd.github.v3+json");
        } else if (lowerUrl.contains("gitlab.com")) {
            headers.set("Accept", "application/json");
        } else if (lowerUrl.contains("openai.com") || lowerUrl.contains("deepseek.com")) {
            headers.set("Accept", "application/json");
        } else {
            headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        }
    }

    private String maskApiKey(String apiKey) {
        if (apiKey == null || apiKey.length() <= 4) {
            return "****";
        }
        return apiKey.substring(0, 4) + "..." + apiKey.substring(apiKey.length() - 4);
    }
}