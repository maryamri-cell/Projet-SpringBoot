package com.plateforme.educational.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatMessageDTO {
    
    private Long id;
    private String userMessage;
    private String aiResponse;
    private String timestamp;
    private String sender; // "student" or "ai"
}
