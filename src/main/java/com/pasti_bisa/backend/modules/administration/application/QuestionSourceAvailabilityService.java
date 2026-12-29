package com.pasti_bisa.backend.modules.administration.application;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.pasti_bisa.backend.modules.administration.application.dto.QuestionSourceAvailabilityDtos.QuestionSourceAvailability;
import com.pasti_bisa.backend.modules.administration.application.dto.QuestionSourceAvailabilityDtos.QuestionSourcePublicationRequest;
import com.pasti_bisa.backend.modules.administration.application.dto.QuestionSourceAvailabilityDtos.QuestionSourceStatusRequest;

@Service
public class QuestionSourceAvailabilityService {
    private final QuestionSourceAvailabilityRepository sources;
    private final AdministrationRepository administration;

    public QuestionSourceAvailabilityService(QuestionSourceAvailabilityRepository sources,AdministrationRepository administration) {
        this.sources= sources;
        this.administration=administration;
    }

    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
    public QuestionSourceAvailability availability(UUID id) {
        return sources.availability(id);
    }

    @Transactional
    public QuestionSourceAvailability status(String email,UUID id,QuestionSourceStatusRequest request,String requestId) {
        UUID actor=administration.requireAdmin(email);
        var change=sources.changeStatus(id,request.status(),request.expectedRevision());
        if(!change.before().equals(change.after())) {
            administration.recordAudit(actor,"QUESTION_SOURCE_STATUS_CHANGED","QUESTION_SET",id,request.reason(),requestId,
                    change.before(),change.after());
        }
        return sources.availability(id);
    }

    /** Persetujuan release hanya menilai isi soal. Siswa baru melihat sumbernya setelah langkah ini. */
    @Transactional
    public QuestionSourceAvailability publication(String email, UUID id, QuestionSourcePublicationRequest request, String requestId) {
        UUID actor = administration.requireAdmin(email);
        var change = sources.changePublication(actor, id, request.published(),
                request.practiceSections(), request.expectedRevision());
        if (!change.before().equals(change.after())) {
            String action = change.before().publishedToStudents() == request.published()
                    ? "QUESTION_SOURCE_PRACTICE_CHANGED"
                    : request.published() ? "QUESTION_SOURCE_PUBLISHED" : "QUESTION_SOURCE_UNPUBLISHED";
            administration.recordAudit(actor, action, "QUESTION_SET", id, request.reason(), requestId,
                    change.before(), change.after());
        }
        return sources.availability(id);
    }
}
