package com.sharebite.controller;

import org.bson.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    @Autowired(required = false)
    private MongoTemplate mongoTemplate;

    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("application", "ShareBite API");
        body.put("timestamp", Instant.now().toString());
        body.put("version", "1.0.0-PROD-MVP");

        if (mongoTemplate != null) {
            try {
                mongoTemplate.executeCommand(new Document("ping", 1));
                body.put("database", "UP");
                body.put("databaseName", mongoTemplate.getDb().getName());
            } catch (Exception e) {
                body.put("database", "DOWN");
            }
        }

        return ResponseEntity.ok(body);
    }
}
