package com.kb.tradeon.controller;

import com.kb.tradeon.client.EcosClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class HealthController {

    private final EcosClient ecosClient;

    public HealthController(EcosClient ecosClient) {
        this.ecosClient = ecosClient;
    }

    @GetMapping("/api/health")
    public String health() {
        return "OK";
    }

    @GetMapping("/api/test-ecos")
    public List<Double> testEcos() {
        return ecosClient.fetchRecentDailyRates(14);
    }
}