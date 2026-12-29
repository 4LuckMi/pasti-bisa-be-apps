package com.pasti_bisa.backend.modules.content.adapter.out.excel;

import static com.pasti_bisa.backend.modules.content.adapter.out.excel.WorkbookV3Layout.MULTIPLE;
import static com.pasti_bisa.backend.modules.content.adapter.out.excel.WorkbookV3Layout.NUMERIC;
import static com.pasti_bisa.backend.modules.content.adapter.out.excel.WorkbookV3Layout.SINGLE;
import static com.pasti_bisa.backend.modules.content.adapter.out.excel.WorkbookV3Layout.STATEMENTS;

import java.util.ArrayList;
import java.util.List;

/** Isi sheet CONTOH untuk template dengan Tipe Soal. Topiknya harus ada di template yang sama. */
final class WorkbookV3Examples {
    private static final String MORE_THAN_ONE = " (Jawaban benar lebih dari satu.)";

    private WorkbookV3Examples() {}

    static List<List<String>> of(String firstSheet) {
        return switch (firstSheet) {
            case "BAHASA_INDONESIA" -> List.of(certificates("Pemahaman Inferensial"), park("Pemahaman Tekstual"), bookstore("Data"));
            case "MATEMATIKA_LANJUT" -> science();
            case "EKONOMI" -> social();
            case "BAHASA_INDONESIA_SMP" -> juniorHigh();
            case "BAHASA_INDONESIA_SD" -> elementary();
            default -> List.of(certificates("Penalaran Deduktif"), park("Isi Bacaan"), bookstore("Penalaran Kuantitatif"),
                    row(4, "Bilangan", NUMERIC, "",
                            "Sebuah mobil menempuh jarak 150 km dalam 4 jam dengan kecepatan tetap. Kecepatan mobil itu adalah ... km/jam.",
                            List.of(), "37,5", "Kecepatan = jarak : waktu = 150 : 4 = 37,5 km/jam.", "Mudah"));
        };
    }

    private static List<String> certificates(String topic) {
        return row(1, topic, SINGLE, "",
                "Semua peserta seminar memperoleh sertifikat. Sebagian mahasiswa adalah peserta seminar. Simpulan yang pasti benar adalah ....",
                List.of("Semua mahasiswa memperoleh sertifikat.", "Sebagian mahasiswa memperoleh sertifikat.",
                        "Semua penerima sertifikat adalah mahasiswa.", "Tidak ada mahasiswa yang memperoleh sertifikat.",
                        "Semua peserta seminar adalah mahasiswa."),
                "B", "Mahasiswa yang menjadi peserta seminar pasti memperoleh sertifikat.", "Sedang");
    }

    private static List<String> park(String topic) {
        return row(2, topic, MULTIPLE, "BC-01", "Pernyataan yang sesuai dengan teks tersebut adalah ...." + MORE_THAN_ONE,
                List.of("Taman saku berada di sela permukiman padat.", "Taman saku memerlukan lahan yang sangat luas.",
                        "Taman saku membantu menyerap air hujan.", "Taman saku menggantikan semua taman kota."),
                "A,C", "Teks menyebut taman saku berada di sela permukiman padat dan membantu menyerap air hujan.", "Sedang");
    }

    private static List<String> bookstore(String topic) {
        return row(3, topic, STATEMENTS, "",
                "Sebuah toko menjual 40 buku pada Senin, 50 buku pada Selasa, dan 35 buku pada Rabu. Tentukan Benar atau Salah untuk setiap pernyataan.",
                List.of("Penjualan tertinggi terjadi pada Selasa.", "Penjualan Rabu lebih tinggi daripada Senin.",
                        "Total penjualan tiga hari adalah 125 buku."),
                "Benar,Salah,Benar", "Penjualan Selasa 50 buku, Rabu lebih rendah daripada Senin, dan totalnya 125 buku.", "Mudah");
    }

    private static List<List<String>> science() {
        return List.of(
                row(1, "Polinomial", SINGLE, "", "Sisa pembagian x^3 - 2x + 5 oleh x - 2 adalah ....", List.of("1", "5", "7", "9", "13"),
                        "D", "Menurut teorema sisa, sisanya adalah f(2) = 8 - 4 + 5 = 9.", "Sedang"),
                row(2, "Dinamika", MULTIPLE, "",
                        "Balok 2 kg yang diam di lantai licin ditarik gaya mendatar 10 N. Pernyataan yang benar adalah ...." + MORE_THAN_ONE,
                        List.of("Percepatan balok 5 m/s^2.", "Percepatan balok 20 m/s^2.", "Kecepatan balok terus bertambah.",
                                "Balok bergerak dengan kecepatan tetap.", "Balok tetap diam."),
                        "A,C", "Percepatan = gaya : massa = 10 : 2 = 5 m/s^2, jadi kecepatannya terus bertambah.", "Sedang"),
                row(3, "Metabolisme Sel", STATEMENTS, "", "Tentukan Benar atau Salah untuk setiap pernyataan tentang enzim.",
                        List.of("Enzim menurunkan energi aktivasi reaksi.", "Enzim habis terpakai setelah satu reaksi.",
                                "Suhu memengaruhi kerja enzim."),
                        "Benar,Salah,Benar", "Enzim menurunkan energi aktivasi, dapat dipakai berulang, dan kerjanya dipengaruhi suhu.", "Mudah"));
    }

    private static List<List<String>> social() {
        return List.of(
                row(1, "Konsep Dasar Ilmu Ekonomi", SINGLE, "",
                        "Rani menolak pekerjaan bergaji Rp3.000.000 per bulan agar bisa menjaga tokonya sendiri. Gaji yang dilepas itu disebut ....",
                        List.of("biaya tetap", "biaya variabel", "biaya produksi", "biaya peluang", "biaya rata-rata"),
                        "D", "Biaya peluang adalah nilai pilihan terbaik yang dilepas saat mengambil pilihan lain.", "Mudah"),
                row(2, "Perubahan Sosial dan Globalisasi", MULTIPLE, "", "Contoh perubahan sosial yang direncanakan adalah ...." + MORE_THAN_ONE,
                        List.of("Program wajib belajar.", "Perpindahan warga akibat gempa.", "Pembangunan jaringan internet desa.",
                                "Perubahan mata pencaharian karena kemarau panjang."),
                        "A,C", "Kedua program itu dirancang lebih dulu, sedangkan dua lainnya terjadi akibat peristiwa alam.", "Sedang"),
                row(3, "Pengantar Ilmu Sejarah", STATEMENTS, "", "Tentukan Benar atau Salah untuk setiap pernyataan tentang sumber sejarah.",
                        List.of("Naskah asli Proklamasi adalah sumber primer.", "Buku pelajaran sejarah adalah sumber primer.",
                                "Wawancara dengan saksi peristiwa adalah sumber lisan."),
                        "Benar,Salah,Benar", "Naskah asli berasal dari peristiwanya, buku pelajaran adalah sumber sekunder, dan wawancara saksi adalah sumber lisan.",
                        "Mudah"));
    }

    private static List<List<String>> juniorHigh() {
        return List.of(
                row(1, "Persamaan dan Pertidaksamaan Linear", SINGLE, "", "Nilai x yang memenuhi 3x + 4 = 19 adalah ....",
                        List.of("3", "4", "5", "6"), "C", "3x = 19 - 4 = 15, jadi x = 5.", "Mudah"),
                park("Pemahaman Tekstual"),
                bookstore("Data"));
    }

    private static List<List<String>> elementary() {
        return List.of(
                row(1, "Bilangan Rasional", SINGLE, "",
                        "Ibu memotong kue menjadi 8 bagian sama besar. Adik makan 2 bagian. Bagian kue yang dimakan adik adalah ....",
                        List.of("1/2", "1/3", "1/4", "1/8"), "C", "Adik makan 2 dari 8 bagian. 2/8 senilai dengan 1/4.", "Mudah"),
                row(2, "Pemahaman Tekstual", MULTIPLE, "BC-01", "Pernyataan yang sesuai dengan teks tersebut adalah ...." + MORE_THAN_ONE,
                        List.of("Dina menyiram tanaman setiap pagi.", "Dina membeli tanaman di pasar.", "Tanaman Dina tumbuh subur."),
                        "A,C", "Teks menyebut Dina menyiram tanaman setiap pagi dan tanamannya tumbuh subur.", "Mudah"),
                bookstore("Penyajian dan Penggunaan Data"));
    }

    /** Urutannya sama dengan kolom sheet soal. Pembahasan selalu diawali kuncinya. */
    private static List<String> row(int number, String topic, String type, String passage, String stem, List<String> options, String key,
            String explanation, String difficulty) {
        var values = new ArrayList<>(List.of(String.valueOf(number), "OK", topic, type, passage, stem, ""));
        for (int index = 0; index < WorkbookV3Layout.LETTERS.size(); index++) {
            values.add(index < options.size() ? options.get(index) : "");
        }
        values.addAll(List.of(key, "Jawaban: " + key + ". " + explanation, "", difficulty));
        return values;
    }
}
