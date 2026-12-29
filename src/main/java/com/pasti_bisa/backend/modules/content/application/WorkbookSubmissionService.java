package com.pasti_bisa.backend.modules.content.application;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.content.application.dto.QuestionSetReleaseDtos.*;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;

/** Langkah staff setelah unggahan V3 selesai diperiksa: unduh file perbaikan atau kirim paket ke admin. */
@Service
public class WorkbookSubmissionService {
    private final WorkbookRepository workbooks;
    private final WorkbookTemplateRepository templates;
    private final ContentRepository content;
    private final QuestionSetReleaseRepository releases;
    private final ImportFileStorage storage;
    private final WorkbookV3Format format;

    public WorkbookSubmissionService(WorkbookRepository workbooks, WorkbookTemplateRepository templates, ContentRepository content,
            QuestionSetReleaseRepository releases, ImportFileStorage storage, WorkbookV3Format format) {
        this.workbooks = workbooks;
        this.templates = templates;
        this.content = content;
        this.releases = releases;
        this.storage = storage;
        this.format = format;
    }

    public record CorrectionFile(String originalName, byte[] bytes) {}

    /** Membaca storage di luar transaksi database. */
    public CorrectionFile correctionFile(UUID batch) throws IOException {
        var info = workbooks.get(batch);
        requireV3(batch);
        List<CandidateIssues> rows = workbooks.invalidRows(batch);
        if (rows.isEmpty()) {
            throw new BusinessException(409, "NO_INVALID_ROWS", "This upload has no invalid rows to correct");
        }
        var work = workbooks.work(batch);
        try (var file = storage.materialize(new StoredFileLocation(work.provider(), work.path()))) {
            return new CorrectionFile(info.originalName(), format.annotate(file.path(), rows));
        }
    }

    /**
     * Menyimpan, menerbitkan, dan mengirim seluruh soal ke antrean admin dalam satu transaksi.
     * Permintaan ulang mengembalikan pengiriman yang sama, kecuali admin sudah menolaknya.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReleaseSummary submit(String email, UUID batch, String reason) {
        UUID actor = content.actor(email);
        var state = workbooks.lockForSubmission(batch);
        requireV3(batch);
        if (state.releaseId() != null) {
            var previous = releases.get(state.releaseId());
            if (!previous.status().equals("REJECTED")) {
                return previous;
            }
        }
        if (!state.status().equals("READY") || state.candidateCount() == 0 || state.invalidCount() > 0) {
            throw new BusinessException(409, "WORKBOOK_NOT_READY", "Every row must pass validation before the upload is sent to an admin");
        }
        var questions = workbooks.save(actor, batch, new SaveWorkbookCandidates(workbooks.candidateIds(batch), reason));
        questions.forEach(question -> content.publish(actor, question.id()));
        // Persetujuan release menggantikan release sebelumnya, jadi soal lama di sumber yang sama harus ikut.
        var draft = releases.create(actor, state.questionSetId(), new CreateReleaseRequest(List.of(), reason));
        var submitted = releases.submit(actor, state.questionSetId(), draft.id(), new ReleaseDecisionRequest(draft.revision(), reason));
        workbooks.submitted(actor, batch, submitted.id(), reason);
        return submitted;
    }

    private void requireV3(UUID batch) {
        UUID version = templates.pinnedVersion(batch);
        if (version == null || templates.get(version).schemaVersion() != WorkbookV3Format.SCHEMA_VERSION) {
            throw new BusinessException(409, "TEMPLATE_V3_REQUIRED", "This action is only available for template V3 uploads");
        }
    }
}
