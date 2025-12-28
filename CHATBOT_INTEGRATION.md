# Instructions: Intégration du Chatbot dans la page course-detail.html

## Localisation dans le fichier

Ouvrez `src/main/resources/templates/student/course-detail.html`

Cherchez la ligne contenant:
```html
<div th:unless="${canGenerateQuiz}" class="alert alert-warning">
```

## Insérez après cette section (approximativement ligne 103-104):

```html
            <!-- Assistant IA Chatbot Section -->
            <div class="content-section" 
                 style="background: linear-gradient(135deg, rgba(102, 126, 234, 0.15) 0%, rgba(118, 75, 162, 0.15) 100%); border: 2px solid rgba(102, 126, 234, 0.4); margin-top: 1.5rem;">
                <div class="section-header">
                    <h3 class="section-title" style="color: var(--accent-purple);">
                        💬 Assistant IA Pédagogique
                    </h3>
                    <p style="color: var(--text-secondary); margin-bottom: 0;">Besoin d'aide? Discutez avec votre tuteur IA 24/7</p>
                </div>
                <p style="color: var(--text-secondary); margin-bottom: 1.5rem;">
                    Posez vos questions sur le contenu du cours et recevez des explications claires et pertinentes. 
                    L'assistant utilise le contenu réel du cours pour vous aider à mieux comprendre.
                </p>
                <div style="display: flex; gap: 1rem; flex-wrap: wrap;">
                    <a th:href="@{/student/courses/{id}/chat(id=${course.id})}" class="btn btn-primary" 
                       style="background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); font-weight: 600;">
                        💬 Ouvrir le Chat IA
                    </a>
                    <button type="button" class="btn" 
                            style="background: rgba(102, 126, 234, 0.1); color: #667eea; border: 1px solid #667eea; font-weight: 500; cursor: pointer;"
                            onclick="alert('Posez une question comme: \n\n- Qu\'est-ce que [concept]?\n- Comment fonctionne [processus]?\n- Pouvez-vous donner un exemple de [sujet]?\n- Expliquez cette partie du cours')">
                        ℹ️ Conseils
                    </button>
                </div>
            </div>
            
```

## Résumé

Cette section ajoute:
- ✅ Un bouton pour accéder au chat IA
- ✅ Une description du service
- ✅ Un bouton "Conseils" pour aider les étudiants
- ✅ Design cohérent avec le reste de l'interface
