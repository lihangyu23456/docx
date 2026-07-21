package com.neu.intelligence.service;

public interface DeepSeekService {
    boolean isConfigured();

    String extractIntelligence(String text);

    String extractIntelligenceWithRelations(String text);
}
