package com.pasti_bisa.backend.modules.content.application;

import java.util.Map;

public interface QuestionPublishingMetrics {
    void record(String name, Map<String,String> dimensions);
}
