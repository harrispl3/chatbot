package com.sinichi.java_developer_agent.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sinichi.java_developer_agent.dto.AgentRequest;
import com.sinichi.java_developer_agent.dto.AgentResponse;
import com.sinichi.java_developer_agent.dto.TestGeneratorRequest;
import com.sinichi.java_developer_agent.service.AgentService;

import jakarta.validation.Valid;

@RestController 
@RequestMapping("/api/agent")
public class AgentController {
    
    private final AgentService agentService;

    public AgentController(AgentService sAgentService){
        this.agentService = sAgentService;
    }

    @PostMapping("/ask")
    public ResponseEntity<AgentResponse> ask(@Valid @RequestBody AgentRequest request){
        String answer = agentService.ask(request.question());

        return ResponseEntity.ok(new AgentResponse(answer));
    }

    @PostMapping("/tests")
    public ResponseEntity<AgentResponse> generateTests(@Valid @RequestBody TestGeneratorRequest request){
        String answer = agentService.generateTests(request.fileName());
        return ResponseEntity.ok(new AgentResponse(answer));
    }
    
}
