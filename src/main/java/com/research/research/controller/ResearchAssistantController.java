package com.research.research.controller;

import com.research.research.ResearchRequest;
import com.research.research.service.ResearchAssistantService;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/research")
@CrossOrigin(origins = "*")
@AllArgsConstructor
public class ResearchAssistantController {
    private final ResearchAssistantService researchAssistantService;



    @PostMapping("/process")
    private ResponseEntity<String> processContent(@RequestBody ResearchRequest request){
        String result = researchAssistantService.processContent(request);
        return ResponseEntity.ok(result);

    }
}
