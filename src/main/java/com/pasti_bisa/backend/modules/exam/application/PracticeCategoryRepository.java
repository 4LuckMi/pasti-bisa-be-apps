package com.pasti_bisa.backend.modules.exam.application;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.pasti_bisa.backend.modules.exam.application.dto.PracticeCategoryDtos.LatestScore;
import com.pasti_bisa.backend.modules.exam.application.dto.PracticeCategoryDtos.PracticeStock;

public interface PracticeCategoryRepository {
    List<String> activeCategories();

    /** Stok latihan yang sudah diterbitkan admin, urut kategori lalu urutan subtes di template. */
    List<PracticeStock> stock();

    Map<String, LatestScore> latestScores(String email);

    /** Menahan perubahan bank soal di kategori ini sampai transaksi selesai, supaya jumlah dan pemilihan soal melihat stok yang sama. */
    void holdPublications(String category);
}
