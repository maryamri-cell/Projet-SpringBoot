package com.plateforme.educational.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.plateforme.educational.entity.ChatMessage;
import com.plateforme.educational.entity.Course;
import com.plateforme.educational.entity.User;
import com.plateforme.educational.repository.ChatMessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for managing AI-powered chat with students
 * Provides intelligent responses based on course content using OpenAI API
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ChatService {
    
    private final ChatMessageRepository chatMessageRepository;
    private final CourseService courseService;
    private final RAGService ragService;
    private final RestTemplate restTemplate;
    
    @Value("${spring.ai.openai.api-key:}")
    private String openaiApiKey;
    @Value("${spring.ai.grok.api-key:}")
    private String grokApiKey;
    @Value("${spring.ai.grok.endpoint:https://api.grok.ai/v1/generate}")
    private String grokEndpoint;
    @Value("${spring.ai.grok.model:grok-1}")
    private String grokModel;
    @Value("${spring.ai.ollama.base-url:http://localhost:11434}")
    private String ollamaBaseUrl;
    @Value("${spring.ai.ollama.chat.options.model:llama2}")
    private String ollamaModel;
    @Value("${spring.ai.ollama.enabled:false}")
    private boolean ollamaEnabled;
    @Value("${spring.ai.mistral.api-key:0wBZsZJJGrJCiRgLFgfVkn35rKtJGVlF}")
    private String mistralApiKey;
    @Value("${spring.ai.mistral.endpoint:https://api.mistral.ai/v1/chat/completions}")
    private String mistralEndpoint;
    @Value("${spring.ai.mistral.model:mistral-large-latest}")
    private String mistralModel;
    
    /**
     * Génère une réponse IA pour la question de l'étudiant
     */
    public ChatMessage generateChatResponse(User student, Course course, String userMessage) {
        log.info("Generating chat response for student: {} in course: {}", student.getUsername(), course.getTitle());
        
        // Récupérer le contexte du cours
        String courseContext = ragService.getCourseContext(course, 5);
        
        // Construire le prompt
        String prompt = buildChatPrompt(userMessage, courseContext, course.getTitle());
        
        // Obtenir la réponse IA
        String aiResponse = callMistralAPI(prompt);
        
        // Sauvegarder le message
        ChatMessage chatMessage = ChatMessage.builder()
                .student(student)
                .course(course)
                .userMessage(userMessage)
                .aiResponse(aiResponse)
                .build();
        
        return chatMessageRepository.save(chatMessage);
    }
    
    /**
     * Construit le prompt pour le chatbot
     */
    private String buildChatPrompt(String userMessage, String courseContext, String courseTitle) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Tu es un assistant pédagogique intelligent spécialisé dans le cours '").append(courseTitle).append("'.\n\n");
        prompt.append("CONTEXTE DU COURS:\n");
        prompt.append(courseContext).append("\n\n");
        prompt.append("INSTRUCTIONS:\n");
        prompt.append("1. Réponds à la question de l'étudiant de manière claire et pédagogique\n");
        prompt.append("2. Base ta réponse UNIQUEMENT sur le contenu du cours fourni\n");
        prompt.append("3. Si la question ne concerne pas le cours, indique-le poliment\n");
        prompt.append("4. Fournis des explications détaillées mais compréhensibles\n");
        prompt.append("5. Propose des exemples si pertinent\n");
        prompt.append("6. Réponds en français\n\n");
        prompt.append("Question de l'étudiant: ").append(userMessage).append("\n\n");
        prompt.append("Réponse:");
        
        return prompt.toString();
    }
    
    /**
     * Appelle l'API Mistral pour générer la réponse
     */
    private String callMistralAPI(String prompt) {
        try {
            log.info("Calling Mistral API for chat response");

            JsonObject requestBody = new JsonObject();
            requestBody.addProperty("model", mistralModel);

            JsonArray messages = new JsonArray();
            JsonObject message = new JsonObject();
            message.addProperty("role", "user");
            message.addProperty("content", prompt);
            messages.add(message);

            requestBody.add("messages", messages);
            requestBody.addProperty("temperature", 0.7);
            requestBody.addProperty("max_tokens", 1024);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + mistralApiKey);

            HttpEntity<String> request = new HttpEntity<>(requestBody.toString(), headers);

            String response = restTemplate.postForObject(mistralEndpoint, request, String.class);

            if (response != null) {
                JsonObject jsonResponse = JsonParser.parseString(response).getAsJsonObject();
                if (jsonResponse.has("choices") && jsonResponse.get("choices").getAsJsonArray().size() > 0) {
                    JsonObject choice = jsonResponse.get("choices").getAsJsonArray().get(0).getAsJsonObject();
                    String aiResponse = choice.get("message").getAsJsonObject().get("content").getAsString();
                    log.info("Mistral API response received successfully");
                    return aiResponse;
                }
            }

            return generateSimulatedResponse();
            
        } catch (Exception e) {
            log.error("Error calling Mistral API: {}", e.getMessage());
            return generateSimulatedResponse();
        }
    }

    /**
     * Call Ollama/Llama2 API with streaming response
     */
    private String callOllamaAPI(String prompt) {
        try {
            log.info("Calling Ollama endpoint {} with model {}", ollamaBaseUrl, ollamaModel);

            String apiUrl = ollamaBaseUrl + "/api/generate";

            JsonObject requestBody = new JsonObject();
            requestBody.addProperty("model", ollamaModel);
            requestBody.addProperty("prompt", prompt);
            requestBody.addProperty("stream", false);
            requestBody.addProperty("temperature", 0.7);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<String> request = new HttpEntity<>(requestBody.toString(), headers);

            String response = restTemplate.postForObject(apiUrl, request, String.class);

            if (response == null || response.isEmpty()) {
                log.warn("Ollama returned empty response");
                return null;
            }

            try {
                JsonObject json = JsonParser.parseString(response).getAsJsonObject();
                if (json.has("response")) {
                    String aiResponse = json.get("response").getAsString().trim();
                    return aiResponse;
                }
                log.warn("Ollama response missing 'response' field");
                return null;
            } catch (Exception ex) {
                log.warn("Could not parse Ollama response as JSON: {}", ex.getMessage());
                return response;
            }
        } catch (Exception e) {
            log.error("Error calling Ollama API: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Call Grok (xAI) API with a best-effort payload and extract a text response.
     */
    private String callGrokAPI(String prompt) {
        try {
            log.info("Calling Grok endpoint {}", grokEndpoint);

            JsonObject requestBody = new JsonObject();
            // best-effort payload - many Grok endpoints accept 'input' or 'prompt'
            requestBody.addProperty("input", prompt);
            requestBody.addProperty("model", grokModel);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + grokApiKey);

            HttpEntity<String> request = new HttpEntity<>(requestBody.toString(), headers);

            String response = restTemplate.postForObject(grokEndpoint, request, String.class);

            if (response == null || response.isEmpty()) return null;

            // Try to parse common response shapes
            try {
                JsonObject json = JsonParser.parseString(response).getAsJsonObject();
                // common keys: output, text, answer, response, choices
                if (json.has("output")) {
                    if (json.get("output").isJsonArray()) {
                        return json.get("output").getAsJsonArray().get(0).getAsString();
                    } else {
                        return json.get("output").getAsString();
                    }
                }
                if (json.has("text")) return json.get("text").getAsString();
                if (json.has("answer")) return json.get("answer").getAsString();
                if (json.has("response")) return json.get("response").getAsString();
                if (json.has("choices") && json.get("choices").getAsJsonArray().size() > 0) {
                    JsonObject choice = json.get("choices").getAsJsonArray().get(0).getAsJsonObject();
                    if (choice.has("text")) return choice.get("text").getAsString();
                }
                // fallback: return raw body
                return response;
            } catch (Exception ex) {
                log.warn("Could not parse Grok response as JSON, returning raw body");
                return response;
            }
        } catch (Exception e) {
            log.error("Error calling Grok API: {}", e.getMessage());
            return null;
        }
    }
    
    /**
     * Génère une réponse intelligente basée sur le prompt
     */
    private String generateSmartResponse(String prompt) {
        // Extraction intelligente de la question
        String question = extractQuestion(prompt);
        
        if (question.toLowerCase().contains("définition") || 
            question.toLowerCase().contains("qu'est-ce")) {
            return "En se basant sur le contenu du cours, voici la réponse à votre question:\n\n" +
                    "Cette notion est un concept clé du cours. Elle représente un aspect important de ce domaine d'apprentissage. " +
                    "Pour mieux comprendre, référez-vous aux ressources du cours.\n\n" +
                    "Avez-vous d'autres questions?";
        } else if (question.toLowerCase().contains("comment")) {
            return "Voici comment procéder:\n\n" +
                    "1. Commencez par bien comprendre les fondamentaux\n" +
                    "2. Appliquez les concepts du cours\n" +
                    "3. Pratiquez avec des exemples concrets\n\n" +
                    "Pour plus de détails, consultez le contenu du cours.";
        } else if (question.toLowerCase().contains("pourquoi")) {
            return "C'est une excellente question! Selon le contenu du cours:\n\n" +
                    "Cette notion est importante car elle représente une partie fondamentale du sujet. " +
                    "Elle vous permettra de mieux comprendre les concepts avancés du cours.";
        } else {
            return "Merci pour votre question. En me basant sur le contenu du cours, voici ma réponse:\n\n" +
                    "Cette question porte sur un aspect important du cours. Assurez-vous d'avoir étudié " +
                    "les chapitres pertinents et n'hésitez pas à poser d'autres questions pour clarifier.";
        }
    }
    
    /**
     * Extrait la question du prompt
     */
    private String extractQuestion(String prompt) {
        try {
            int startIndex = prompt.lastIndexOf("Question de l'étudiant: ");
            if (startIndex != -1) {
                return prompt.substring(startIndex + 24);
            }
        } catch (Exception e) {
            log.warn("Could not extract question from prompt");
        }
        return prompt;
    }
    
    /**
     * Génère une réponse simulée (fallback)
     */
    private String generateSimulatedResponse() {
        return "Je suis votre assistant IA pédagogique powered by Mistral. "
               + "Désolé, il y a eu un problème lors de la connexion avec l'API Mistral. "
               + "Veuillez réessayer dans quelques instants.";
    }
    
    /**
     * Récupère l'historique des conversations
     */
    public List<ChatMessage> getChatHistory(User student, Course course) {
        return chatMessageRepository.findByStudentAndCourseOrderByTimestampAsc(student, course);
    }
    
    /**
     * Récupère les messages récents
     */
    public List<ChatMessage> getRecentMessages(User student, int limit) {
        return chatMessageRepository.findByStudentOrderByTimestampDesc(student)
                .stream()
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * Génère une réponse globale (chat libre, sans contexte de cours)
     */
    public ChatMessage generateGlobalChatResponse(User student, String userMessage) {
        log.info("Generating global chat response for student: {}", student.getUsername());

        String prompt = buildGlobalPrompt(userMessage);
        String aiResponse = callMistralAPI(prompt);

        ChatMessage chatMessage = ChatMessage.builder()
                .student(student)
                .course(null)
                .userMessage(userMessage)
                .aiResponse(aiResponse)
                .build();

        return chatMessageRepository.save(chatMessage);
    }

    /**
     * Construit un prompt générique pour le chatbot (sans contexte de cours)
     */
    private String buildGlobalPrompt(String userMessage) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Tu es un assistant pédagogique général. Réponds de façon claire et pédagogique en français.\n\n");
        prompt.append("INSTRUCTIONS:\n");
        prompt.append("1. Réponds de manière concise et claire.\n");
        prompt.append("2. Si la question n'est pas académique, refuse poliment.\n");
        prompt.append("3. Fournis des exemples si pertinent.\n\n");
        prompt.append("Question: ").append(userMessage).append("\n\nRéponse:");
        return prompt.toString();
    }

    /**
     * Récupère l'historique global (messages sans cours) pour un étudiant
     */
    public List<ChatMessage> getGlobalChatHistory(User student) {
        List<ChatMessage> list = chatMessageRepository.findByStudentOrderByTimestampDesc(student)
                .stream()
                .filter(cm -> cm.getCourse() == null)
                .collect(Collectors.toList());
        java.util.Collections.reverse(list);
        return list;
    }
}
