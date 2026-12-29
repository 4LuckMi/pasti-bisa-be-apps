package com.pasti_bisa.backend.modules.administration.application;

import java.util.List;
import java.util.UUID;

import com.pasti_bisa.backend.modules.administration.application.dto.QuestionSourceAvailabilityDtos.PracticeSectionRequest;
import com.pasti_bisa.backend.modules.administration.application.dto.QuestionSourceAvailabilityDtos.QuestionSourceAvailability;
import com.pasti_bisa.backend.modules.administration.application.dto.QuestionSourceAvailabilityDtos.QuestionSourceStatusChange;

public interface QuestionSourceAvailabilityRepository {
    QuestionSourceAvailability availability(UUID id);
    QuestionSourceStatusChange changeStatus(UUID id,String status,long expectedRevision);
    QuestionSourceStatusChange changePublication(UUID actor,UUID id,boolean published,
            List<PracticeSectionRequest> practiceSections,long expectedRevision);
}
