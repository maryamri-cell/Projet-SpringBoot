package com.plateforme.educational.controller;

import com.plateforme.educational.entity.Evaluation;
import com.plateforme.educational.service.EvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/debug")
@RequiredArgsConstructor
public class AdminDebugController {

    private final EvaluationService evaluationService;

    @GetMapping("/evaluations")
    public List<Map<String, Object>> listEvaluations() {
        List<Evaluation> evals = evaluationService.findAll();
        List<Map<String, Object>> out = new ArrayList<>();
        for (Evaluation e : evals) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", e.getId());
            m.put("title", e.getTitle());
            m.put("courseId", e.getCourse() != null ? e.getCourse().getId() : null);
            m.put("active", e.isActive());
            m.put("startDate", e.getStartDate());
            m.put("endDate", e.getEndDate());
            m.put("questions", e.getTotalQuestions());
            out.add(m);
        }
        return out;
    }
}
