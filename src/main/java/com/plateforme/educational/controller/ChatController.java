package com.plateforme.educational.controller;

import com.plateforme.educational.dto.ChatMessageDTO;
import com.plateforme.educational.entity.ChatMessage;
import com.plateforme.educational.entity.Course;
import com.plateforme.educational.entity.User;
import com.plateforme.educational.service.ChatService;
import com.plateforme.educational.service.CourseService;
import com.plateforme.educational.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {
    
    private final ChatService chatService;
    private final CourseService courseService;
    private final UserService userService;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    
    /**
     * Envoie un message au chatbot et obtient une réponse
     */
    @PostMapping("/message/{courseId}")
    public ResponseEntity<Map<String, Object>> sendMessage(
            @PathVariable Long courseId,
            @RequestBody Map<String, String> request,
            Authentication authentication) {
        
        String userMessage = request.get("message");
        if (userMessage == null || userMessage.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Message cannot be empty"));
        }
        
        try {
            User student = userService.findByUsername(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("Student not found"));
            
            Course course = courseService.findById(courseId)
                    .orElseThrow(() -> new RuntimeException("Course not found"));
            
            // Vérifier que l'étudiant est inscrit
            if (!courseService.isStudentEnrolled(courseId, student.getId())) {
                return ResponseEntity.status(403).body(Map.of("error", "Not enrolled in this course"));
            }
            
            // Générer la réponse IA
            ChatMessage chatMessage = chatService.generateChatResponse(student, course, userMessage);
            
            // Formatter la réponse
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("id", chatMessage.getId());
            response.put("userMessage", chatMessage.getUserMessage());
            response.put("aiResponse", chatMessage.getAiResponse());
            response.put("timestamp", chatMessage.getTimestamp().format(DATE_FORMATTER));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Récupère l'historique de chat pour un cours
     */
    @GetMapping("/history/{courseId}")
    public ResponseEntity<Map<String, Object>> getChatHistory(
            @PathVariable Long courseId,
            Authentication authentication) {
        
        try {
            User student = userService.findByUsername(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("Student not found"));
            
            Course course = courseService.findById(courseId)
                    .orElseThrow(() -> new RuntimeException("Course not found"));
            
            if (!courseService.isStudentEnrolled(courseId, student.getId())) {
                return ResponseEntity.status(403).body(Map.of("error", "Not enrolled in this course"));
            }
            
            List<ChatMessage> history = chatService.getChatHistory(student, course);
            
            List<ChatMessageDTO> messages = history.stream()
                    .flatMap(cm -> {
                        List<ChatMessageDTO> msgs = new java.util.ArrayList<>();
                        
                        // Message de l'étudiant
                        msgs.add(ChatMessageDTO.builder()
                                .id(cm.getId())
                                .userMessage(cm.getUserMessage())
                                .sender("student")
                                .timestamp(cm.getTimestamp().format(DATE_FORMATTER))
                                .build());
                        
                        // Réponse de l'IA
                        msgs.add(ChatMessageDTO.builder()
                                .id(cm.getId())
                                .aiResponse(cm.getAiResponse())
                                .sender("ai")
                                .timestamp(cm.getTimestamp().format(DATE_FORMATTER))
                                .build());
                        
                        return msgs.stream();
                    })
                    .collect(Collectors.toList());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("messages", messages);
            response.put("count", history.size());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Envoie un message au chatbot global (sans cours) et obtient une réponse
     */
    @PostMapping("/message")
    public ResponseEntity<Map<String, Object>> sendGlobalMessage(
            @RequestBody Map<String, String> request,
            Authentication authentication) {
        String userMessage = request.get("message");
        if (userMessage == null || userMessage.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Message cannot be empty"));
        }
        try {
            User student = userService.findByUsername(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("Student not found"));

            ChatMessage chatMessage = chatService.generateGlobalChatResponse(student, userMessage);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("id", chatMessage.getId());
            response.put("userMessage", chatMessage.getUserMessage());
            response.put("aiResponse", chatMessage.getAiResponse());
            response.put("timestamp", chatMessage.getTimestamp().format(DATE_FORMATTER));

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Récupère l'historique global (messages sans cours) pour l'utilisateur authentifié
     */
    @GetMapping("/history")
    public ResponseEntity<Map<String, Object>> getGlobalHistory(Authentication authentication) {
        try {
            User student = userService.findByUsername(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("Student not found"));

            List<ChatMessage> history = chatService.getGlobalChatHistory(student);

            List<ChatMessageDTO> messages = history.stream()
                    .flatMap(cm -> {
                        List<ChatMessageDTO> msgs = new java.util.ArrayList<>();

                        msgs.add(ChatMessageDTO.builder()
                                .id(cm.getId())
                                .userMessage(cm.getUserMessage())
                                .sender("student")
                                .timestamp(cm.getTimestamp().format(DATE_FORMATTER))
                                .build());

                        msgs.add(ChatMessageDTO.builder()
                                .id(cm.getId())
                                .aiResponse(cm.getAiResponse())
                                .sender("ai")
                                .timestamp(cm.getTimestamp().format(DATE_FORMATTER))
                                .build());

                        return msgs.stream();
                    })
                    .collect(Collectors.toList());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("messages", messages);
            response.put("count", history.size());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }
}
