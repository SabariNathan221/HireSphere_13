package com.resumescreening.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Translates non-English resumes to English through a LibreTranslate server (https://libretranslate.com). */
@Service
public class TranslationService {

    private static final Logger log = LoggerFactory.getLogger(TranslationService.class);
    private static final int CHUNK_SIZE = 3500;

    public record Outcome(String text, boolean translated, String warning) {
    }

    private final RestClient client;
    private final String apiKey;

    public TranslationService(@Value("${app.translation.url:}") String url,
                              @Value("${app.translation.api-key:}") String apiKey,
                              @Value("${app.translation.timeout-ms:20000}") int timeoutMs) {
        this.apiKey = apiKey;
        if (url == null || url.isBlank()) {
            this.client = null;
        } else {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(timeoutMs);
            factory.setReadTimeout(timeoutMs);
            this.client = RestClient.builder()
                    .baseUrl(url.trim().replaceAll("/+$", ""))
                    .requestFactory(factory)
                    .build();
        }
    }

    public boolean isConfigured() {
        return client != null;
    }

    public Outcome translateToEnglish(String text, String languageCode) {
        if (languageCode == null || languageCode.equals(LanguageService.UNKNOWN) || languageCode.equalsIgnoreCase("en")) {
            return new Outcome(text, false, null);
        }
        if (client == null) {
            return new Outcome(text, false, "Resume appears to be in '" + languageCode
                    + "' but translation is not configured (set LIBRETRANSLATE_URL). Skills were matched on the original text.");
        }
        String source = languageCode.contains("-") ? languageCode.substring(0, languageCode.indexOf('-')) : languageCode;
        try {
            StringBuilder out = new StringBuilder();
            for (String chunk : chunk(text)) {
                Map<String, Object> body = new HashMap<>();
                body.put("q", chunk);
                body.put("source", source);
                body.put("target", "en");
                body.put("format", "text");
                if (apiKey != null && !apiKey.isBlank()) {
                    body.put("api_key", apiKey);
                }
                Map<String, Object> response = client.post()
                        .uri("/translate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(new ParameterizedTypeReference<Map<String, Object>>() {
                        });
                Object translated = response == null ? null : response.get("translatedText");
                if (translated == null) {
                    throw new IllegalStateException("Translation service returned no text");
                }
                out.append(translated).append('\n');
            }
            return new Outcome(out.toString().strip(), true, null);
        } catch (RuntimeException e) {
            log.warn("Translation failed for language {}: {}", languageCode, e.getMessage());
            return new Outcome(text, false, "Translation from '" + languageCode
                    + "' failed (" + e.getClass().getSimpleName() + "). Skills were matched on the original text.");
        }
    }

    static List<String> chunk(String text) {
        List<String> chunks = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String line : text.split("\\R")) {
            while (line.length() > CHUNK_SIZE) {
                if (current.length() > 0) {
                    chunks.add(current.toString());
                    current.setLength(0);
                }
                chunks.add(line.substring(0, CHUNK_SIZE));
                line = line.substring(CHUNK_SIZE);
            }
            if (current.length() + line.length() + 1 > CHUNK_SIZE && current.length() > 0) {
                chunks.add(current.toString());
                current.setLength(0);
            }
            current.append(line).append('\n');
        }
        if (current.length() > 0) {
            chunks.add(current.toString());
        }
        return chunks;
    }
}
