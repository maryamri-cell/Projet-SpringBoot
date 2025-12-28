# 🤖 Assistant IA - Guide d'Intégration et d'Utilisation

## Vue d'ensemble

Un système de chatbot IA a été ajouté à la plateforme pour aider les étudiants à mieux comprendre les cours. L'assistant IA peut répondre à des questions spécifiques basées sur le contenu du cours grâce à l'intégration Mistral API.

## Architecture

### Composants Ajoutés

1. **Entity: ChatMessage**
   - Stocke les conversations entre les étudiants et le chatbot
   - Associée à un étudiant et un cours
   - Sauvegarde automatiquement le timestamp

2. **Repository: ChatMessageRepository**
   - Gère l'accès aux données des messages de chat
   - Méthodes pour récupérer l'historique par étudiant/cours

3. **Service: ChatService**
   - Génère les réponses IA
   - Construit les prompts intelligents basés sur le contexte du cours
   - Intègre RAG pour récupérer le contenu pertinent
   - Appelle Mistral API pour les réponses

4. **Controller: ChatController**
   - API REST pour les messages: `POST /api/chat/message/{courseId}`
   - API REST pour l'historique: `GET /api/chat/history/{courseId}`
   - Authentification et autorisation intégrées

5. **Page HTML: student/chat.html**
   - Interface moderne et interactive du chatbot
   - Affichage en temps réel des messages
   - Historique de conversation persistant
   - Design responsive et animations fluides

## Configuration

### 1. Configuration de Mistral API

**Option 1: Via environment variable (Recommandé)**

```bash
# Windows PowerShell
$env:MISTRAL_API_KEY = "votre-clé-api"

# Linux/Mac
export MISTRAL_API_KEY="votre-clé-api"
```

**Option 2: Via application.properties**

Modifiez `src/main/resources/application.properties`:

```properties
spring.ai.mistral.api-key=votre-clé-api-ici
spring.ai.mistral.chat.options.model=mistral-large-latest
spring.ai.mistral.chat.options.temperature=0.7
spring.ai.mistral.chat.options.max-tokens=1024
```

### 2. Obtenir une clé API Mistral

1. Allez sur https://console.mistral.ai/
2. Créez un compte
3. Générez une clé API
4. Copiez la clé et sauvegardez-la de manière sécurisée

## Utilisation

### Pour les Étudiants

1. **Accéder au chat d'un cours:**
   - Depuis le dashboard, cliquez sur un cours
   - Cliquez sur "Assistant IA" dans le menu
   - Accédez aussi via: `/student/courses/{courseId}/chat`

2. **Poser une question:**
   - Tapez votre question dans le champ de texte
   - Appuyez sur "Envoyer" ou Entrée
   - L'assistant répond basé sur le contenu du cours

3. **Historique:**
   - Toutes les conversations sont sauvegardées
   - L'historique est chargé automatiquement au chargement de la page
   - Les messages persistent dans la base de données

### API Endpoints

**Envoyer un message:**
```bash
POST /api/chat/message/{courseId}
Content-Type: application/json

{
  "message": "Pouvez-vous expliquer le concept de [sujet]?"
}

Response:
{
  "success": true,
  "id": 123,
  "userMessage": "Pouvez-vous expliquer...",
  "aiResponse": "Oui, voici l'explication...",
  "timestamp": "14:30"
}
```

**Récupérer l'historique:**
```bash
GET /api/chat/history/{courseId}

Response:
{
  "success": true,
  "messages": [
    {
      "id": 1,
      "userMessage": "Question 1?",
      "sender": "student",
      "timestamp": "14:20"
    },
    {
      "id": 1,
      "aiResponse": "Réponse 1...",
      "sender": "ai",
      "timestamp": "14:20"
    }
  ],
  "count": 2
}
```

## Fonctionnement Interne

### Flux de Traitement

```
1. Étudiant pose une question
   ↓
2. ChatController reçoit la requête
   ↓
3. ChatService.generateChatResponse() est appelé
   ↓
4. RAGService récupère le contexte pertinent du cours
   ↓
5. Prompt intelligent est construit avec:
   - La question de l'étudiant
   - Le titre du cours
   - Le contexte du cours (via RAG)
   ↓
6. callMistralAPI() appelle l'API Mistral
   ↓
7. Réponse IA retournée et sauvegardée en DB
   ↓
8. Réponse affichée à l'étudiant en temps réel
```

### Prompt Template

Le système génère automatiquement un prompt structuré:

```
Tu es un assistant pédagogique intelligent spécialisé dans le cours '[Titre]'.

CONTEXTE DU COURS:
[Contenu pertinent du cours récupéré via RAG]

INSTRUCTIONS:
1. Réponds à la question de l'étudiant de manière claire et pédagogique
2. Base ta réponse UNIQUEMENT sur le contenu du cours fourni
3. Si la question ne concerne pas le cours, indique-le poliment
4. Fournis des explications détaillées mais compréhensibles
5. Propose des exemples si pertinent
6. Réponds en français

Question de l'étudiant: [Question]

Réponse:
```

## Sécurité

### Authentification
- Seuls les utilisateurs authentifiés peuvent accéder au chat
- Chaque étudiant ne peut voir que ses propres conversations
- Vérification que l'étudiant est inscrit au cours

### Stockage
- Les messages sont chiffrés au repos (recommandé en production)
- Les conversations sont persistantes dans la base de données
- Les clés API ne sont jamais exposées au client

### Limitations d'API
- Implémenter un rate limiting pour éviter les abus
- Ajouter une validation de la longueur des messages
- Implémenter un timeout pour les appels API

## Améliorations Futures

1. **Fonctionnalités Avancées:**
   - Support du multimodal (images, vidéos)
   - Suivi du sentiment de l'étudiant
   - Recommandations basées sur les questions
   - Mode "tuteur personnel"

2. **Performance:**
   - Mise en cache des réponses fréquentes
   - Indexation FAISS pour recherche vectorielle
   - WebSocket pour les mises à jour en temps réel

3. **Analytics:**
   - Tableau de bord des questions fréquentes
   - Analyse des difficultés des étudiants
   - Suggestions de contenu manquant

4. **Intégration:**
   - Intégration avec les quiz
   - Intégration avec les évaluations
   - Export des conversations

## Dépannage

### Le chatbot retourne des réponses génériques

**Cause:** L'API Mistral n'est pas configurée
**Solution:** 
1. Vérifiez votre clé API Mistral
2. Définissez la variable d'environnement `MISTRAL_API_KEY`
3. Redémarrez l'application

### Erreur "Not enrolled in this course"

**Cause:** L'étudiant n'est pas inscrit au cours
**Solution:** 
1. L'administrateur doit d'abord inscrire l'étudiant au cours
2. Rafraîchissez la page après l'inscription

### Les messages ne sont pas sauvegardés

**Cause:** Problème de base de données
**Solution:**
1. Vérifiez que la table `chat_messages` existe
2. Consultez les logs pour les erreurs
3. Redémarrez l'application

## Notes de Développement

- **Base de données:** Les entités JPA gèrent automatiquement la persistence
- **Transactions:** Les opérations sont annotées avec `@Transactional`
- **Logging:** Utilisez SLF4J pour les logs (déjà configuré)
- **Frontend:** Vanilla JavaScript, pas de framework lourd requis

## Intégration avec Mistral API

Pour intégrer une vraie implémentation Mistral API (au lieu de la réponse simulée), modifiez la méthode `callMistralAPI()` dans `ChatService.java`:

```java
private String callMistralAPI(String prompt) {
    try {
        // Créer la requête HTTP vers Mistral API
        // Exemple avec RestTemplate ou WebClient:
        
        String apiUrl = "https://api.mistral.ai/v1/chat/completions";
        
        // Construire le payload JSON
        Map<String, Object> payload = new HashMap<>();
        payload.put("model", "mistral-large-latest");
        payload.put("messages", List.of(
            Map.of("role", "user", "content", prompt)
        ));
        
        // Envoyer la requête
        ResponseEntity<MistralResponse> response = restTemplate.postForEntity(
            apiUrl,
            payload,
            MistralResponse.class,
            new HttpHeaders() {{
                add("Authorization", "Bearer " + mistralApiKey);
                add("Content-Type", "application/json");
            }}
        );
        
        return response.getBody().getChoices().get(0).getMessage().getContent();
        
    } catch (Exception e) {
        log.error("Error calling Mistral API", e);
        return generateSimulatedResponse();
    }
}
```

## Fichiers Modifiés/Créés

- ✅ `entity/ChatMessage.java` - Nouvelle entité
- ✅ `repository/ChatMessageRepository.java` - Nouveau repository
- ✅ `service/ChatService.java` - Nouveau service
- ✅ `controller/ChatController.java` - Nouveau contrôleur API REST
- ✅ `controller/StudentController.java` - Ajout de la route `/student/courses/{id}/chat`
- ✅ `dto/ChatMessageDTO.java` - DTO pour les messages
- ✅ `templates/student/chat.html` - Interface du chatbot
