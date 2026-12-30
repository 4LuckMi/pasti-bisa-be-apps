package com.pasti_bisa.backend.modules.exam.application;

import java.util.List;
import java.util.UUID;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.Blueprint;

/** Blueprint sekali pakai untuk sesi yang dimulai siswa langsung dari bank soal. */
public interface SessionBlueprintRepository {
    Blueprint create(SessionBlueprint session);

    record SessionBlueprint(UUID examTypeId, String mode, String title, UUID sourceId, int secondsPerQuestion,
            String repeatPolicy, List<SessionSection> sections) {}

    record SessionSection(UUID subtestId, int questionCount, List<UUID> sources) {}
}
