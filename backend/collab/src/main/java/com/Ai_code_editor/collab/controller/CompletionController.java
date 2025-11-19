package com.Ai_code_editor.collab.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.Ai_code_editor.collab.model.CompletionRequest;
import com.Ai_code_editor.collab.model.CompletionResponse;
import com.Ai_code_editor.collab.service.GeminiService;

import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:4200")
public class CompletionController {

    @Autowired
    private GeminiService geminiService;

    @PostMapping("/complete")
    public ResponseEntity<CompletionResponse> getCompletions(
            @RequestBody CompletionRequest request) {
        
        List<String> completions = geminiService.getCompletions(
                request.getCodeContext(),
                request.getCursorPosition()
        );

        CompletionResponse response = new CompletionResponse();
        response.setCompletions(completions);
        
        return ResponseEntity.ok(response);
    }
}