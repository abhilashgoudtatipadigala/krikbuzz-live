package com.krikbuzz.service;
import com.fasterxml.jackson.databind.JsonNode;import com.fasterxml.jackson.databind.ObjectMapper;import org.springframework.beans.factory.annotation.Value;import org.springframework.stereotype.Service;import org.springframework.web.client.RestClient;import java.util.*;
@Service public class ChatModerationService {
 @Value("${app.gemini-api-key:}") String key;private final RestClient client=RestClient.create();private final ObjectMapper mapper=new ObjectMapper();
 public boolean isAbusive(String text){if(key!=null&&!key.isBlank()){try{String prompt="Classify this user chat message for personal abuse, harassment, hate or threats. Return exactly SAFE or BLOCK. Message: "+text;String raw=client.post().uri("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key="+key).body(Map.of("contents",List.of(Map.of("parts",List.of(Map.of("text",prompt)))))).retrieve().body(String.class);JsonNode root=mapper.readTree(raw);String verdict=root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("").trim().toUpperCase();return verdict.startsWith("BLOCK");}catch(Exception e){System.err.println("AI moderation fallback: "+e.getMessage());}}
 String lower=text.toLowerCase();return List.of("idiot","stupid","hate you","kill yourself","bastard","motherfucker").stream().anyMatch(lower::contains);
 }
}
