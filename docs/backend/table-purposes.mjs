// Penjelasan tabel dari migrasi V22-V44, ditambah tabel lama yang statusnya sudah berubah.
export const addedTablePurposes = {
  subscription: ['Aktif', 'Masa langganan dari pembayaran yang diterima, serta pencabutan oleh admin.'],
  purchase_order: ['Aktif', 'Order checkout: harga, voucher, dan status pembayaran.'],
  payment_event: ['Aktif', 'Catatan notifikasi pembayaran yang sudah diperiksa, tanpa data rahasia.'],
  entitlement_grant: ['Aktif', 'Hak akses per order, dibuat setelah pembayaran diterima.'],
  payment_presentation: ['Aktif', 'Instruksi bayar Core API per order: QR, nomor virtual account, atau tautan e-wallet.'],
  voucher: ['Aktif', 'Voucher potongan nominal, masa berlaku, dan batas pemakaian.'],
  voucher_redemption: ['Aktif', 'Pemakaian voucher per order: RESERVED, USED, atau RELEASED.'],

  quota_day: ['Aktif', 'Jumlah tryout yang dimulai per akun dan tanggal WIB.'],
  quota_configuration: ['Aktif', 'Batas tryout harian per tingkat keanggotaan.'],
  quota_product: ['Aktif', 'Tambahan kuota yang bisa ditukar dengan poin.'],
  quota_grant: ['Aktif', 'Tambahan kuota hasil penukaran beserta sisa dan masa berlakunya.'],
  points_balance: ['Aktif', 'Saldo poin terakhir per akun.'],
  points_ledger: ['Aktif', 'Riwayat setiap penambahan dan pengurangan poin.'],
  points_rule: ['Aktif', 'Jumlah poin per jenis kejadian.'],
  goal_configuration: ['Aktif', 'Target belajar harian dan mingguan per tingkat keanggotaan, terversi.'],

  exam_form: ['Aktif', 'Form berisi soal tetap untuk tryout, event, dan tantangan mingguan.'],
  exam_form_item: ['Aktif', 'Versi soal dan posisinya dalam form.'],
  exam_form_set: ['Aktif', 'Kumpulan varian form dari satu versi blueprint.'],
  leaderboard_cohort: ['Aktif', 'Event atau kelompok peringkat beserta jadwal dan aturannya.'],
  leaderboard_entry: ['Aktif', 'Hasil dan peringkat peserta.'],
  leaderboard_participant: ['Aktif', 'Pendaftaran peserta event dan sesi yang dipakai.'],
  leaderboard_form_assignment: ['Aktif', 'Varian form yang ditetapkan untuk tiap peserta tantangan.'],
  leaderboard_integrity_review: ['Aktif', 'Keputusan pemeriksaan integritas peserta.'],
  leaderboard_snapshot_run: ['Aktif', 'Satu pengambilan pembanding peringkat per hari WIB.'],
  leaderboard_snapshot_entry: ['Aktif', 'Peringkat dan skor peserta pada satu pembanding.'],
  tryout_integrity_event: ['Aktif', 'Pelanggaran keluar tab atau layar penuh pada sesi tryout.'],

  initial_assessment_track: ['Aktif', 'Identitas asesmen awal per jenis ujian.'],
  initial_assessment_version: ['Aktif', 'Versi asesmen: durasi, aturan nilai, dan status terbit.'],
  initial_assessment_item: ['Aktif', 'Dua belas soal tetap dalam satu versi asesmen.'],
  question_set_release: ['Aktif', 'Rilis sumber soal beserta keputusan admin.'],
  question_set_release_item: ['Aktif', 'Versi soal yang dibekukan dalam rilis.'],
  staff_bulk_publish_request: ['Aktif', 'Permintaan publikasi massal agar pengulangan tidak diproses dua kali.'],
  staff_bulk_publish_item: ['Aktif', 'Soal yang diterbitkan dalam satu publikasi massal.'],

  admin_catalog_request: ['Aktif', 'Respons mutasi katalog admin yang disimpan per Idempotency-Key.'],
  question_publishing_metric: ['Aktif', 'Hitungan kejadian dalam alur publikasi soal.'],
  request_rate_limit: ['Aktif', 'Hitungan permintaan per jendela waktu; data lama dihapus worker.'],
  visitor_event: ['Aktif', 'Kejadian pengunjung untuk analitik; ID pengunjung disimpan sebagai hash.']
};
