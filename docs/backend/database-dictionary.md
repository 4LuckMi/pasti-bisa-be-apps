# Kamus tabel PostgreSQL

[Indeks](README.md) · [ERD dan model data](02-database.md) · [Metadata JSON](database-schema.json)

Snapshot schema public V55, 30 Desember 2026: **81 tabel**, **679 kolom**. Metadata diambil tanpa baris pengguna/kredensial. flyway_schema_history tidak dimasukkan.

Constraint dan index ditulis sebagai definisi PostgreSQL aktual. PK/unique kadang juga mempunyai index; keduanya ditampilkan untuk audit. Foreign key composite jangan disederhanakan menjadi FK tunggal saat mengubah schema.

## Inventaris

| Tabel | Status implementasi | Tanggung jawab |
|---|---|---|
| [admin_catalog_request](#admin-catalog-request) | Aktif | Respons mutasi katalog admin yang disimpan per Idempotency-Key. |
| [answer](#answer) | Aktif | Jawaban terakhir/revision; bukan semua event autosave. |
| [answer_selection](#answer-selection) | Aktif | Himpunan pilihan terakhir per attempt_item; ID opsi wajib milik versi snapshot. Backfill jawaban tunggal V13. |
| [app_user](#app-user) | Aktif | Akun, email canonical, BCrypt atau password null SSO, status dan tipe produk. |
| [attempt](#attempt) | Aktif | Sesi pengguna; entitlement_snapshot belum diisi aturan hak produk. |
| [attempt_item](#attempt-item) | Aktif | Snapshot referensi versi dan urutan opsi. |
| [audit_event](#audit-event) | Sebagian | Audit sejumlah mutasi konten; belum seluruh tindakan sistem. |
| [blueprint](#blueprint) | Aktif/read + fixture | Identitas katalog atau blueprint practice internal. |
| [blueprint_section](#blueprint-section) | Aktif | Kebutuhan/filter pool per section. |
| [blueprint_section_source](#blueprint-section-source) | Aktif | Sumber yang diizinkan per section; immutable setelah versi blueprint diterbitkan. |
| [blueprint_version](#blueprint-version) | Aktif | Durasi dan policy konfigurasi terversi. |
| [email_verification_token](#email-verification-token) | Schema saja | Hash/expiry token; endpoint/mail belum ada. |
| [entitlement_grant](#entitlement-grant) | Aktif | Hak akses per order, dibuat setelah pembayaran diterima. |
| [exam_category](#exam-category) | Aktif/admin | Kategori taksonomi dengan kode stabil. |
| [exam_form](#exam-form) | Aktif | Form berisi soal tetap untuk tryout, event, dan tantangan mingguan. |
| [exam_form_item](#exam-form-item) | Aktif | Versi soal dan posisinya dalam form. |
| [exam_form_set](#exam-form-set) | Aktif | Kumpulan varian form dari satu versi blueprint. |
| [exam_type](#exam-type) | Aktif/admin | Jenis ujian dalam kategori; parent immutable. |
| [goal_configuration](#goal-configuration) | Aktif | Target belajar harian dan mingguan per tingkat keanggotaan, terversi. |
| [import_batch](#import-batch) | Aktif | Lingkup, status dan statistik batch PDF. |
| [import_candidate](#import-candidate) | Aktif | Ekstraksi/koreksi/flag dan hubungan master. |
| [import_candidate_asset](#import-candidate-asset) | Aktif | Referensi gambar file privat ke kandidat, bagian soal/opsi/pembahasan dan urutannya. |
| [import_sheet](#import-sheet) | Aktif | Pemetaan sheet XLSX ke subtes, urutan dan status staging. |
| [initial_assessment_item](#initial-assessment-item) | Aktif | Dua belas soal tetap dalam satu versi asesmen. |
| [initial_assessment_track](#initial-assessment-track) | Aktif | Identitas asesmen awal per jenis ujian. |
| [initial_assessment_version](#initial-assessment-version) | Aktif | Versi asesmen: durasi, aturan nilai, dan status terbit. |
| [job](#job) | Aktif | Antrean persisten dengan dedup/retry/lease token. |
| [leaderboard_cohort](#leaderboard-cohort) | Aktif | Event atau kelompok peringkat beserta jadwal dan aturannya. |
| [leaderboard_entry](#leaderboard-entry) | Aktif | Hasil dan peringkat peserta. |
| [leaderboard_form_assignment](#leaderboard-form-assignment) | Aktif | Varian form yang ditetapkan untuk tiap peserta tantangan. |
| [leaderboard_integrity_review](#leaderboard-integrity-review) | Aktif | Keputusan pemeriksaan integritas peserta. |
| [leaderboard_participant](#leaderboard-participant) | Aktif | Pendaftaran peserta event dan sesi yang dipakai. |
| [leaderboard_snapshot_entry](#leaderboard-snapshot-entry) | Aktif | Peringkat dan skor peserta pada satu pembanding. |
| [leaderboard_snapshot_run](#leaderboard-snapshot-run) | Aktif | Satu pengambilan pembanding peringkat per hari WIB. |
| [oauth_account](#oauth-account) | Aktif | Relasi provider-subject ke akun. |
| [password_reset_token](#password-reset-token) | Schema saja | Hash/expiry token; endpoint/mail belum ada. |
| [payment_event](#payment-event) | Aktif | Catatan notifikasi pembayaran yang sudah diperiksa, tanpa data rahasia. |
| [payment_presentation](#payment-presentation) | Aktif | Instruksi bayar Core API per order: QR, nomor virtual account, atau tautan e-wallet. |
| [plan](#plan) | Admin terversi | Keluarga harga/manfaat immutable dan revisi penjualan. |
| [points_balance](#points-balance) | Aktif | Saldo poin terakhir per akun. |
| [points_ledger](#points-ledger) | Aktif | Riwayat setiap penambahan dan pengurangan poin. |
| [points_rule](#points-rule) | Aktif | Jumlah poin per jenis kejadian. |
| [practice_exam_limit](#practice-exam-limit) | Aktif | Batas soal per sesi latihan campuran untuk tiap jenis ujian, diatur admin. |
| [purchase_order](#purchase-order) | Aktif | Order checkout: harga, voucher, dan status pembayaran. |
| [question](#question) | Aktif | Keluarga soal dan archive/provenance kandidat. |
| [question_asset](#question-asset) | Read + schema | Asset privat versi; belum upload/attach authoring API. |
| [question_option](#question-option) | Aktif | Opsi/kunci/bobot per versi. |
| [question_publishing_metric](#question-publishing-metric) | Aktif | Hitungan kejadian dalam alur publikasi soal. |
| [question_set](#question-set) | Aktif | Identitas sumber jenis ujian/tahun immutable, status ACTIVE atau ARCHIVED. |
| [question_set_item](#question-set-item) | Aktif | Keanggotaan N:M master soal, kode sumber per subtes dan composite FK lingkup. |
| [question_set_practice_section](#question-set-practice-section) | Aktif | Jumlah soal terbanyak per sesi latihan untuk tiap subtes, diatur admin saat publish. |
| [question_set_release](#question-set-release) | Aktif | Rilis sumber soal beserta keputusan admin. |
| [question_set_release_item](#question-set-release-item) | Aktif | Versi soal yang dibekukan dalam rilis. |
| [question_version](#question-version) | Aktif | Konten/sumber/status versi; editor_revision untuk edit draft. |
| [quota_configuration](#quota-configuration) | Aktif | Batas tryout harian per tingkat keanggotaan. |
| [quota_day](#quota-day) | Aktif | Jumlah tryout yang dimulai per akun dan tanggal WIB. |
| [quota_grant](#quota-grant) | Aktif | Tambahan kuota hasil penukaran beserta sisa dan masa berlakunya. |
| [quota_product](#quota-product) | Aktif | Tambahan kuota yang bisa ditukar dengan poin. |
| [quota_usage](#quota-usage) | Aktif | Satu pemakaian kuota per attempt. |
| [refund_request](#refund-request) | Kasus operasional | Permintaan idempoten PENDING_PROVIDER; tidak memindahkan uang. |
| [request_rate_limit](#request-rate-limit) | Aktif | Hitungan permintaan per jendela waktu; data lama dihapus worker. |
| [score_run](#score-run) | Aktif | Hasil, policyVersion, correctionVersion dan input hash. |
| [score_section](#score-section) | Aktif | Rincian hasil per subtes. |
| [scoring_policy](#scoring-policy) | Aktif | Konfigurasi scoring terversi. |
| [staff_bulk_publish_item](#staff-bulk-publish-item) | Aktif | Soal yang diterbitkan dalam satu publikasi massal. |
| [staff_bulk_publish_request](#staff-bulk-publish-request) | Aktif | Permintaan publikasi massal agar pengulangan tidak diproses dua kali. |
| [stored_file](#stored-file) | Aktif | Metadata file; binary tetap disk privat. |
| [subscription](#subscription) | Aktif | Masa langganan dari pembayaran yang diterima, serta pencabutan oleh admin. |
| [subtest](#subtest) | Aktif/admin | Subtes dalam jenis ujian; parent immutable. |
| [target](#target) | Aktif | Tujuan institusi/program; belum master institusi resmi. |
| [topic](#topic) | Aktif/admin | Topik dalam subtes; parent immutable. |
| [trial_result](#trial-result) | Aktif | Skor coba 5 soal yang dikirim browser; satu per akun dan hanya untuk ditampilkan. |
| [tryout_integrity_event](#tryout-integrity-event) | Aktif | Pelanggaran keluar tab atau layar penuh pada sesi tryout. |
| [user_profile](#user-profile) | Aktif | Profil siswa, sekolah/kelas, target dan consent/opt-in. |
| [user_role](#user-role) | Aktif | Role many-to-many berbasis kode; tidak menciptakan superuser otomatis. |
| [visitor_event](#visitor-event) | Aktif | Kejadian pengunjung untuk analitik; ID pengunjung disimpan sebagai hash. |
| [voucher](#voucher) | Aktif | Voucher potongan nominal, masa berlaku, dan batas pemakaian. |
| [voucher_redemption](#voucher-redemption) | Aktif | Pemakaian voucher per order: RESERVED, USED, atau RELEASED. |
| [workbook_template](#workbook-template) | Aktif | Identitas template resmi per jenis ujian. |
| [workbook_template_sheet](#workbook-template-sheet) | Aktif | Pemetaan tetap nama/urutan sheet ke subtes dengan guard lingkup jenis ujian. |
| [workbook_template_version](#workbook-template-version) | Aktif | Versi header dan urutan template, immutable setelah PUBLISHED. |

<a id="admin-catalog-request"></a>
## admin_catalog_request

**Aktif** — Respons mutasi katalog admin yang disimpan per Idempotency-Key.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| actor_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| request_key | character varying(128) | Tidak | — | Field request_key pada admin_catalog_request; tipe/batas dijaga definisi di bawah. Lihat primary key. |
| request_hash | character(64) | Tidak | — | SHA-256 mode/target/count untuk deteksi replay berbeda. |
| response | jsonb | Tidak | — | Field response pada admin_catalog_request; tipe/batas dijaga definisi di bawah. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `admin_catalog_request_actor_id_fkey`: `FOREIGN KEY (actor_id) REFERENCES app_user(id)`
- `admin_catalog_request_pkey`: `PRIMARY KEY (actor_id, request_key)`

### Index

- `admin_catalog_request_pkey`: `CREATE UNIQUE INDEX admin_catalog_request_pkey ON public.admin_catalog_request USING btree (actor_id, request_key)`

<a id="answer"></a>
## answer

**Aktif** — Jawaban terakhir/revision; bukan semua event autosave.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| attempt_item_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| selected_option_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| revision | integer | Tidak | 0 | Revision jawaban terakhir. |
| flagged | boolean | Tidak | false | Field flagged pada answer; tipe/batas dijaga definisi di bawah. |
| received_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| response_payload | jsonb | Ya | — | Field response_payload pada answer; tipe/batas dijaga definisi di bawah. |

### Constraint

- `answer_attempt_item_id_fkey`: `FOREIGN KEY (attempt_item_id) REFERENCES attempt_item(id)`
- `answer_pkey`: `PRIMARY KEY (attempt_item_id)`
- `answer_revision_check`: `CHECK ((revision >= 0))`
- `answer_selected_option_id_fkey`: `FOREIGN KEY (selected_option_id) REFERENCES question_option(id)`

### Index

- `answer_goal_received_idx`: `CREATE INDEX answer_goal_received_idx ON public.answer USING btree (received_at, attempt_item_id)`
- `answer_pkey`: `CREATE UNIQUE INDEX answer_pkey ON public.answer USING btree (attempt_item_id)`

### Trigger

- `answer_attempt_state_guard`: `CREATE TRIGGER answer_attempt_state_guard BEFORE INSERT OR DELETE OR UPDATE ON public.answer FOR EACH ROW EXECUTE FUNCTION guard_answer_attempt_state()`
- `answer_option_version_guard`: `CREATE TRIGGER answer_option_version_guard BEFORE INSERT OR UPDATE OF attempt_item_id, selected_option_id ON public.answer FOR EACH ROW EXECUTE FUNCTION validate_answer_option_version()`

<a id="answer-selection"></a>
## answer_selection

**Aktif** — Himpunan pilihan terakhir per attempt_item; ID opsi wajib milik versi snapshot. Backfill jawaban tunggal V13.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| attempt_item_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| option_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |

### Constraint

- `answer_selection_attempt_item_id_fkey`: `FOREIGN KEY (attempt_item_id) REFERENCES answer(attempt_item_id)`
- `answer_selection_option_id_fkey`: `FOREIGN KEY (option_id) REFERENCES question_option(id)`
- `answer_selection_pkey`: `PRIMARY KEY (attempt_item_id, option_id)`

### Index

- `answer_selection_pkey`: `CREATE UNIQUE INDEX answer_selection_pkey ON public.answer_selection USING btree (attempt_item_id, option_id)`

### Trigger

- `answer_selection_guard`: `CREATE TRIGGER answer_selection_guard BEFORE INSERT OR DELETE OR UPDATE ON public.answer_selection FOR EACH ROW EXECUTE FUNCTION guard_answer_selection()`

<a id="app-user"></a>
## app_user

**Aktif** — Akun, email canonical, BCrypt atau password null SSO, status dan tipe produk.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| email | character varying(320) | Tidak | — | Email tampil/input akun. |
| email_canonical | character varying(320) | Tidak | — | Email normalized untuk lookup unik. |
| password_hash | character varying(255) | Ya | — | Hash BCrypt; rahasia, boleh NULL untuk SSO. |
| display_name | character varying(120) | Tidak | — | Field display_name pada app_user; tipe/batas dijaga definisi di bawah. |
| status | character varying(24) | Tidak | 'ACTIVE'::character varying | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| email_verified_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| updated_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| user_type | character varying(32) | Tidak | 'SISWA'::character varying | Tipe produk, default SISWA. |
| auth_revision | bigint | Tidak | 0 | Field auth_revision pada app_user; tipe/batas dijaga definisi di bawah. |

### Constraint

- `app_user_auth_revision_check`: `CHECK ((auth_revision >= 0))`
- `app_user_email_canonical_key`: `UNIQUE (email_canonical)`
- `app_user_pkey`: `PRIMARY KEY (id)`
- `app_user_status_check`: `CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'SUSPENDED'::character varying, 'PENDING_VERIFICATION'::character varying])::text[])))`

### Index

- `app_user_email_canonical_key`: `CREATE UNIQUE INDEX app_user_email_canonical_key ON public.app_user USING btree (email_canonical)`
- `app_user_pkey`: `CREATE UNIQUE INDEX app_user_pkey ON public.app_user USING btree (id)`

### Trigger

- `account_session_revision`: `CREATE TRIGGER account_session_revision BEFORE UPDATE ON public.app_user FOR EACH ROW EXECUTE FUNCTION invalidate_account_sessions()`
- `app_user_create_profile`: `CREATE TRIGGER app_user_create_profile AFTER INSERT ON public.app_user FOR EACH ROW EXECUTE FUNCTION create_user_profile()`

<a id="attempt"></a>
## attempt

**Aktif** — Sesi pengguna; entitlement_snapshot belum diisi aturan hak produk.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| user_id | uuid | Tidak | — | FK pemilik/pengguna. |
| blueprint_version_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| mode | character varying(24) | Tidak | — | Field mode pada attempt; tipe/batas dijaga definisi di bawah. |
| status | character varying(24) | Tidak | — | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| idempotency_key | character varying(128) | Tidak | — | Key client scoped per pengguna/order. |
| started_at | timestamp with time zone | Tidak | — | Timestamp lifecycle sesuai konteks tabel. |
| deadline_at | timestamp with time zone | Tidak | — | Timestamp lifecycle sesuai konteks tabel. |
| finalized_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| entitlement_snapshot | jsonb | Tidak | '{}'::jsonb | Disiapkan untuk snapshot hak; start saat ini menggunakan default DB. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| form_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| request_hash | character(64) | Ya | — | SHA-256 mode/target/count untuk deteksi replay berbeda. |
| terminal_reason | character varying(24) | Ya | — | Reason SUBMITTED/ABANDONED/TIMED_OUT pada flow attempt. |
| initial_assessment_version_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| leaderboard_cohort_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| last_activity_at | timestamp with time zone | Ya | now() | Timestamp lifecycle sesuai konteks tabel. |
| assessment_track_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |

### Constraint

- `attempt_assessment_track_id_fkey`: `FOREIGN KEY (assessment_track_id) REFERENCES initial_assessment_track(id) ON DELETE RESTRICT`
- `attempt_blueprint_version_id_fkey`: `FOREIGN KEY (blueprint_version_id) REFERENCES blueprint_version(id)`
- `attempt_check`: `CHECK ((deadline_at > started_at))`
- `attempt_form_blueprint_fk`: `FOREIGN KEY (form_id, blueprint_version_id) REFERENCES exam_form(id, blueprint_version_id) ON DELETE RESTRICT`
- `attempt_id_user_unique`: `UNIQUE (id, user_id)`
- `attempt_initial_assessment_version_id_fkey`: `FOREIGN KEY (initial_assessment_version_id) REFERENCES initial_assessment_version(id)`
- `attempt_leaderboard_cohort_id_fkey`: `FOREIGN KEY (leaderboard_cohort_id) REFERENCES leaderboard_cohort(id) ON DELETE RESTRICT`
- `attempt_pkey`: `PRIMARY KEY (id)`
- `attempt_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id)`
- `attempt_user_id_idempotency_key_key`: `UNIQUE (user_id, idempotency_key)`

### Index

- `attempt_dashboard_activity_idx`: `CREATE INDEX attempt_dashboard_activity_idx ON public.attempt USING btree (user_id, last_activity_at, finalized_at)`
- `attempt_deadline_idx`: `CREATE INDEX attempt_deadline_idx ON public.attempt USING btree (deadline_at) WHERE ((status)::text = 'IN_PROGRESS'::text)`
- `attempt_goal_daily_idx`: `CREATE INDEX attempt_goal_daily_idx ON public.attempt USING btree (user_id, started_at, status)`
- `attempt_id_user_unique`: `CREATE UNIQUE INDEX attempt_id_user_unique ON public.attempt USING btree (id, user_id)`
- `attempt_leaderboard_event_idx`: `CREATE INDEX attempt_leaderboard_event_idx ON public.attempt USING btree (leaderboard_cohort_id, status)`
- `attempt_one_active_per_user_idx`: `CREATE UNIQUE INDEX attempt_one_active_per_user_idx ON public.attempt USING btree (user_id) WHERE ((status)::text = ANY ((ARRAY['IN_PROGRESS'::character varying, 'FINALIZING'::character varying])::text[]))`
- `attempt_one_per_leaderboard_event_idx`: `CREATE UNIQUE INDEX attempt_one_per_leaderboard_event_idx ON public.attempt USING btree (leaderboard_cohort_id, user_id) WHERE (leaderboard_cohort_id IS NOT NULL)`
- `attempt_pkey`: `CREATE UNIQUE INDEX attempt_pkey ON public.attempt USING btree (id)`
- `attempt_user_finalized_idx`: `CREATE INDEX attempt_user_finalized_idx ON public.attempt USING btree (user_id, finalized_at DESC, id) WHERE ((status)::text = 'COMPLETED'::text)`
- `attempt_user_id_idempotency_key_key`: `CREATE UNIQUE INDEX attempt_user_id_idempotency_key_key ON public.attempt USING btree (user_id, idempotency_key)`
- `attempt_user_started_idx`: `CREATE INDEX attempt_user_started_idx ON public.attempt USING btree (user_id, started_at DESC)`
- `initial_assessment_attempt_user_idx`: `CREATE INDEX initial_assessment_attempt_user_idx ON public.attempt USING btree (user_id, started_at DESC) WHERE ((mode)::text = 'ASSESSMENT'::text)`
- `initial_assessment_once_per_user_track_idx`: `CREATE UNIQUE INDEX initial_assessment_once_per_user_track_idx ON public.attempt USING btree (user_id, assessment_track_id) WHERE (((mode)::text = 'ASSESSMENT'::text) AND ((status)::text = 'COMPLETED'::text) AND (assessment_track_id IS NOT NULL))`

### Trigger

- `attempt_assessment_track_guard`: `CREATE TRIGGER attempt_assessment_track_guard BEFORE INSERT OR UPDATE OF initial_assessment_version_id, assessment_track_id ON public.attempt FOR EACH ROW EXECUTE FUNCTION validate_attempt_assessment_track()`
- `attempt_blueprint_form_guard`: `CREATE TRIGGER attempt_blueprint_form_guard BEFORE INSERT OR UPDATE OF blueprint_version_id, form_id ON public.attempt FOR EACH ROW EXECUTE FUNCTION validate_attempt_blueprint_and_form()`

<a id="attempt-item"></a>
## attempt_item

**Aktif** — Snapshot referensi versi dan urutan opsi.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| attempt_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| question_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| question_version_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| section_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| position | integer | Tidak | — | Field position pada attempt_item; tipe/batas dijaga definisi di bawah. |
| option_order | jsonb | Tidak | — | JSON array kode opsi urutan snapshot. |

### Constraint

- `attempt_item_attempt_id_fkey`: `FOREIGN KEY (attempt_id) REFERENCES attempt(id)`
- `attempt_item_attempt_id_position_key`: `UNIQUE (attempt_id, "position")`
- `attempt_item_attempt_id_question_id_key`: `UNIQUE (attempt_id, question_id)`
- `attempt_item_pkey`: `PRIMARY KEY (id)`
- `attempt_item_question_id_fkey`: `FOREIGN KEY (question_id) REFERENCES question(id)`
- `attempt_item_question_version_id_fkey`: `FOREIGN KEY (question_version_id) REFERENCES question_version(id)`
- `attempt_item_section_id_fkey`: `FOREIGN KEY (section_id) REFERENCES blueprint_section(id)`
- `attempt_item_version_belongs_to_question_fk`: `FOREIGN KEY (question_id, question_version_id) REFERENCES question_version(question_id, id) ON DELETE RESTRICT`

### Index

- `attempt_item_attempt_id_position_key`: `CREATE UNIQUE INDEX attempt_item_attempt_id_position_key ON public.attempt_item USING btree (attempt_id, "position")`
- `attempt_item_attempt_id_question_id_key`: `CREATE UNIQUE INDEX attempt_item_attempt_id_question_id_key ON public.attempt_item USING btree (attempt_id, question_id)`
- `attempt_item_pkey`: `CREATE UNIQUE INDEX attempt_item_pkey ON public.attempt_item USING btree (id)`
- `attempt_item_question_idx`: `CREATE INDEX attempt_item_question_idx ON public.attempt_item USING btree (question_id, attempt_id)`
- `attempt_item_seen_idx`: `CREATE INDEX attempt_item_seen_idx ON public.attempt_item USING btree (question_id, attempt_id)`

### Trigger

- `attempt_item_immutable_guard`: `CREATE TRIGGER attempt_item_immutable_guard BEFORE DELETE OR UPDATE ON public.attempt_item FOR EACH ROW EXECUTE FUNCTION guard_frozen_attempt_item()`
- `attempt_item_snapshot_guard`: `CREATE TRIGGER attempt_item_snapshot_guard BEFORE INSERT OR UPDATE OF attempt_id, question_id, question_version_id, section_id ON public.attempt_item FOR EACH ROW EXECUTE FUNCTION validate_attempt_item_snapshot()`

<a id="audit-event"></a>
## audit_event

**Sebagian** — Audit sejumlah mutasi konten; belum seluruh tindakan sistem.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| actor_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| action | character varying(100) | Tidak | — | Field action pada audit_event; tipe/batas dijaga definisi di bawah. |
| entity_type | character varying(80) | Tidak | — | Field entity_type pada audit_event; tipe/batas dijaga definisi di bawah. |
| entity_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| reason | text | Ya | — | Field reason pada audit_event; tipe/batas dijaga definisi di bawah. |
| request_id | character varying(100) | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| occurred_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| before_redacted | jsonb | Ya | — | Data audit sebelum perubahan yang tersensor; belum seluruh flow mengisi. |
| after_redacted | jsonb | Ya | — | Data audit sesudah perubahan yang tersensor; belum seluruh flow mengisi. |

### Constraint

- `audit_event_actor_id_fkey`: `FOREIGN KEY (actor_id) REFERENCES app_user(id)`
- `audit_event_pkey`: `PRIMARY KEY (id)`

### Index

- `audit_actor_time_idx`: `CREATE INDEX audit_actor_time_idx ON public.audit_event USING btree (actor_id, occurred_at DESC)`
- `audit_entity_time_idx`: `CREATE INDEX audit_entity_time_idx ON public.audit_event USING btree (entity_type, entity_id, occurred_at DESC)`
- `audit_event_pkey`: `CREATE UNIQUE INDEX audit_event_pkey ON public.audit_event USING btree (id)`
- `audit_time_idx`: `CREATE INDEX audit_time_idx ON public.audit_event USING btree (occurred_at DESC, id DESC)`

<a id="blueprint"></a>
## blueprint

**Aktif/read + fixture** — Identitas katalog atau blueprint practice internal.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| exam_type_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| code | character varying(80) | Tidak | — | Field code pada blueprint; tipe/batas dijaga definisi di bawah. |
| title | character varying(180) | Tidak | — | Field title pada blueprint; tipe/batas dijaga definisi di bawah. |
| status | character varying(24) | Tidak | 'DRAFT'::character varying | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| active_version_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| mode | character varying(16) | Tidak | 'TRYOUT'::character varying | Field mode pada blueprint; tipe/batas dijaga definisi di bawah. |
| demo | boolean | Tidak | false | Field demo pada blueprint; tipe/batas dijaga definisi di bawah. |
| source_question_set_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| revision | bigint | Tidak | 0 | Revision jawaban terakhir. |
| package_number | integer | Ya | — | Field package_number pada blueprint; tipe/batas dijaga definisi di bawah. |
| edition_year | integer | Ya | — | Field edition_year pada blueprint; tipe/batas dijaga definisi di bawah. |
| description | character varying(500) | Ya | — | Field description pada blueprint; tipe/batas dijaga definisi di bawah. |

### Constraint

- `blueprint_active_version_fk`: `FOREIGN KEY (active_version_id, id) REFERENCES blueprint_version(id, blueprint_id) ON DELETE RESTRICT`
- `blueprint_edition_year_check`: `CHECK (((edition_year >= 2000) AND (edition_year <= 2200)))`
- `blueprint_exam_type_id_code_key`: `UNIQUE (exam_type_id, code)`
- `blueprint_exam_type_id_fkey`: `FOREIGN KEY (exam_type_id) REFERENCES exam_type(id)`
- `blueprint_mode_check`: `CHECK (((mode)::text = ANY ((ARRAY['TRYOUT'::character varying, 'PRACTICE'::character varying, 'ASSESSMENT'::character varying])::text[])))`
- `blueprint_package_number_check`: `CHECK ((package_number > 0))`
- `blueprint_pkey`: `PRIMARY KEY (id)`
- `blueprint_revision_check`: `CHECK ((revision >= 0))`
- `blueprint_source_question_set_id_fkey`: `FOREIGN KEY (source_question_set_id) REFERENCES question_set(id)`

### Index

- `blueprint_exam_type_id_code_key`: `CREATE UNIQUE INDEX blueprint_exam_type_id_code_key ON public.blueprint USING btree (exam_type_id, code)`
- `blueprint_pkey`: `CREATE UNIQUE INDEX blueprint_pkey ON public.blueprint USING btree (id)`
- `blueprint_source_idx`: `CREATE INDEX blueprint_source_idx ON public.blueprint USING btree (source_question_set_id) WHERE (source_question_set_id IS NOT NULL)`

### Trigger

- `blueprint_revision_guard`: `CREATE TRIGGER blueprint_revision_guard BEFORE UPDATE ON public.blueprint FOR EACH ROW EXECUTE FUNCTION bump_blueprint_revision()`

<a id="blueprint-section"></a>
## blueprint_section

**Aktif** — Kebutuhan/filter pool per section.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| blueprint_version_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| subtest_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| position | integer | Tidak | — | Field position pada blueprint_section; tipe/batas dijaga definisi di bawah. |
| item_count | integer | Tidak | — | Field item_count pada blueprint_section; tipe/batas dijaga definisi di bawah. |
| filters | jsonb | Tidak | '{}'::jsonb | Field filters pada blueprint_section; tipe/batas dijaga definisi di bawah. |

### Constraint

- `blueprint_section_blueprint_version_id_fkey`: `FOREIGN KEY (blueprint_version_id) REFERENCES blueprint_version(id)`
- `blueprint_section_blueprint_version_id_position_key`: `UNIQUE (blueprint_version_id, "position")`
- `blueprint_section_item_count_check`: `CHECK ((item_count > 0))`
- `blueprint_section_pkey`: `PRIMARY KEY (id)`
- `blueprint_section_subtest_id_fkey`: `FOREIGN KEY (subtest_id) REFERENCES subtest(id)`

### Index

- `blueprint_section_blueprint_version_id_position_key`: `CREATE UNIQUE INDEX blueprint_section_blueprint_version_id_position_key ON public.blueprint_section USING btree (blueprint_version_id, "position")`
- `blueprint_section_pkey`: `CREATE UNIQUE INDEX blueprint_section_pkey ON public.blueprint_section USING btree (id)`

### Trigger

- `blueprint_section_immutable_guard`: `CREATE TRIGGER blueprint_section_immutable_guard BEFORE INSERT OR DELETE OR UPDATE ON public.blueprint_section FOR EACH ROW EXECUTE FUNCTION prevent_frozen_blueprint_section_changes()`
- `blueprint_section_subtest_guard`: `CREATE TRIGGER blueprint_section_subtest_guard BEFORE INSERT OR UPDATE OF blueprint_version_id, subtest_id ON public.blueprint_section FOR EACH ROW EXECUTE FUNCTION validate_blueprint_section_subtest()`

<a id="blueprint-section-source"></a>
## blueprint_section_source

**Aktif** — Sumber yang diizinkan per section; immutable setelah versi blueprint diterbitkan.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| section_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| question_set_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |

### Constraint

- `blueprint_section_source_pkey`: `PRIMARY KEY (section_id, question_set_id)`
- `blueprint_section_source_question_set_id_fkey`: `FOREIGN KEY (question_set_id) REFERENCES question_set(id)`
- `blueprint_section_source_section_id_fkey`: `FOREIGN KEY (section_id) REFERENCES blueprint_section(id)`

### Index

- `blueprint_section_source_pkey`: `CREATE UNIQUE INDEX blueprint_section_source_pkey ON public.blueprint_section_source USING btree (section_id, question_set_id)`

### Trigger

- `section_source_guard`: `CREATE TRIGGER section_source_guard BEFORE INSERT OR DELETE OR UPDATE ON public.blueprint_section_source FOR EACH ROW EXECUTE FUNCTION guard_section_source()`
- `section_usage_guard`: `CREATE TRIGGER section_usage_guard BEFORE INSERT OR UPDATE ON public.blueprint_section_source FOR EACH ROW EXECUTE FUNCTION check_section_usage()`

<a id="blueprint-version"></a>
## blueprint_version

**Aktif** — Durasi dan policy konfigurasi terversi.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| blueprint_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| version | integer | Tidak | — | Field version pada blueprint_version; tipe/batas dijaga definisi di bawah. |
| duration_seconds | integer | Tidak | — | Field duration_seconds pada blueprint_version; tipe/batas dijaga definisi di bawah. |
| scoring_policy | jsonb | Tidak | — | Field scoring_policy pada blueprint_version; tipe/batas dijaga definisi di bawah. |
| status | character varying(24) | Tidak | 'DRAFT'::character varying | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| effective_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| scoring_policy_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |

### Constraint

- `blueprint_version_blueprint_id_fkey`: `FOREIGN KEY (blueprint_id) REFERENCES blueprint(id)`
- `blueprint_version_blueprint_id_version_key`: `UNIQUE (blueprint_id, version)`
- `blueprint_version_duration_seconds_check`: `CHECK ((duration_seconds > 0))`
- `blueprint_version_id_blueprint_unique`: `UNIQUE (id, blueprint_id)`
- `blueprint_version_pkey`: `PRIMARY KEY (id)`
- `blueprint_version_scoring_policy_fk`: `FOREIGN KEY (scoring_policy_id) REFERENCES scoring_policy(id) ON DELETE RESTRICT`
- `blueprint_version_version_check`: `CHECK ((version > 0))`

### Index

- `blueprint_version_blueprint_id_version_key`: `CREATE UNIQUE INDEX blueprint_version_blueprint_id_version_key ON public.blueprint_version USING btree (blueprint_id, version)`
- `blueprint_version_id_blueprint_unique`: `CREATE UNIQUE INDEX blueprint_version_id_blueprint_unique ON public.blueprint_version USING btree (id, blueprint_id)`
- `blueprint_version_pkey`: `CREATE UNIQUE INDEX blueprint_version_pkey ON public.blueprint_version USING btree (id)`

### Trigger

- `blueprint_version_immutable_guard`: `CREATE TRIGGER blueprint_version_immutable_guard BEFORE DELETE OR UPDATE ON public.blueprint_version FOR EACH ROW EXECUTE FUNCTION prevent_published_blueprint_version_changes()`

<a id="email-verification-token"></a>
## email_verification_token

**Schema saja** — Hash/expiry token; endpoint/mail belum ada.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | gen_random_uuid() | UUID identitas record. Lihat primary key. |
| user_id | uuid | Tidak | — | FK pemilik/pengguna. |
| token_hash | character(64) | Tidak | — | Hash token sensitif, bukan token mentah. |
| expires_at | timestamp with time zone | Tidak | — | Timestamp lifecycle sesuai konteks tabel. |
| consumed_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `email_verification_token_pkey`: `PRIMARY KEY (id)`
- `email_verification_token_token_hash_key`: `UNIQUE (token_hash)`
- `email_verification_token_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE CASCADE`

### Index

- `email_verification_token_pkey`: `CREATE UNIQUE INDEX email_verification_token_pkey ON public.email_verification_token USING btree (id)`
- `email_verification_token_token_hash_key`: `CREATE UNIQUE INDEX email_verification_token_token_hash_key ON public.email_verification_token USING btree (token_hash)`
- `email_verification_user_created_idx`: `CREATE INDEX email_verification_user_created_idx ON public.email_verification_token USING btree (user_id, created_at DESC)`

<a id="entitlement-grant"></a>
## entitlement_grant

**Aktif** — Hak akses per order, dibuat setelah pembayaran diterima.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| user_id | uuid | Tidak | — | FK pemilik/pengguna. |
| order_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| starts_at | timestamp with time zone | Tidak | — | Timestamp lifecycle sesuai konteks tabel. |
| ends_at | timestamp with time zone | Tidak | — | Timestamp lifecycle sesuai konteks tabel. |
| revoked_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| revoke_reason | text | Ya | — | Field revoke_reason pada entitlement_grant; tipe/batas dijaga definisi di bawah. |
| subscription_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |

### Constraint

- `entitlement_grant_check`: `CHECK ((ends_at > starts_at))`
- `entitlement_grant_order_id_fkey`: `FOREIGN KEY (order_id) REFERENCES purchase_order(id)`
- `entitlement_grant_order_id_key`: `UNIQUE (order_id)`
- `entitlement_grant_pkey`: `PRIMARY KEY (id)`
- `entitlement_grant_subscription_id_fkey`: `FOREIGN KEY (subscription_id) REFERENCES subscription(id) ON DELETE RESTRICT`
- `entitlement_grant_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id)`

### Index

- `entitlement_grant_order_id_key`: `CREATE UNIQUE INDEX entitlement_grant_order_id_key ON public.entitlement_grant USING btree (order_id)`
- `entitlement_grant_pkey`: `CREATE UNIQUE INDEX entitlement_grant_pkey ON public.entitlement_grant USING btree (id)`
- `entitlement_user_interval_idx`: `CREATE INDEX entitlement_user_interval_idx ON public.entitlement_grant USING btree (user_id, starts_at, ends_at)`

### Trigger

- `entitlement_subscription_guard`: `CREATE TRIGGER entitlement_subscription_guard BEFORE INSERT OR UPDATE OF user_id, subscription_id, starts_at, ends_at ON public.entitlement_grant FOR EACH ROW EXECUTE FUNCTION validate_entitlement_subscription()`

<a id="exam-category"></a>
## exam_category

**Aktif/admin** — Kategori taksonomi dengan kode stabil.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| code | character varying(40) | Tidak | — | Field code pada exam_category; tipe/batas dijaga definisi di bawah. |
| name | character varying(120) | Tidak | — | Field name pada exam_category; tipe/batas dijaga definisi di bawah. |
| active | boolean | Tidak | true | Field active pada exam_category; tipe/batas dijaga definisi di bawah. |

### Constraint

- `exam_category_code_key`: `UNIQUE (code)`
- `exam_category_pkey`: `PRIMARY KEY (id)`

### Index

- `exam_category_code_key`: `CREATE UNIQUE INDEX exam_category_code_key ON public.exam_category USING btree (code)`
- `exam_category_pkey`: `CREATE UNIQUE INDEX exam_category_pkey ON public.exam_category USING btree (id)`

<a id="exam-form"></a>
## exam_form

**Aktif** — Form berisi soal tetap untuk tryout, event, dan tantangan mingguan.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | gen_random_uuid() | UUID identitas record. Lihat primary key. |
| blueprint_version_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| label | character varying(120) | Tidak | — | Field label pada exam_form; tipe/batas dijaga definisi di bawah. |
| status | character varying(24) | Tidak | 'DRAFT'::character varying | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| form_set_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| variant_number | integer | Ya | — | Field variant_number pada exam_form; tipe/batas dijaga definisi di bawah. |
| composition_signature | character varying(64) | Ya | — | Field composition_signature pada exam_form; tipe/batas dijaga definisi di bawah. |

### Constraint

- `exam_form_blueprint_version_id_fkey`: `FOREIGN KEY (blueprint_version_id) REFERENCES blueprint_version(id) ON DELETE RESTRICT`
- `exam_form_blueprint_version_id_label_key`: `UNIQUE (blueprint_version_id, label)`
- `exam_form_form_set_id_fkey`: `FOREIGN KEY (form_set_id) REFERENCES exam_form_set(id) ON DELETE RESTRICT`
- `exam_form_id_blueprint_version_id_key`: `UNIQUE (id, blueprint_version_id)`
- `exam_form_pkey`: `PRIMARY KEY (id)`
- `exam_form_set_blueprint_fk`: `FOREIGN KEY (form_set_id, blueprint_version_id) REFERENCES exam_form_set(id, blueprint_version_id) ON DELETE RESTRICT`
- `exam_form_variant_number_check`: `CHECK (((variant_number >= 1) AND (variant_number <= 20)))`

### Index

- `exam_form_blueprint_version_id_label_key`: `CREATE UNIQUE INDEX exam_form_blueprint_version_id_label_key ON public.exam_form USING btree (blueprint_version_id, label)`
- `exam_form_id_blueprint_version_id_key`: `CREATE UNIQUE INDEX exam_form_id_blueprint_version_id_key ON public.exam_form USING btree (id, blueprint_version_id)`
- `exam_form_pkey`: `CREATE UNIQUE INDEX exam_form_pkey ON public.exam_form USING btree (id)`
- `exam_form_set_variant_idx`: `CREATE UNIQUE INDEX exam_form_set_variant_idx ON public.exam_form USING btree (form_set_id, variant_number) WHERE (form_set_id IS NOT NULL)`

### Trigger

- `exam_form_immutable_guard`: `CREATE TRIGGER exam_form_immutable_guard BEFORE DELETE OR UPDATE ON public.exam_form FOR EACH ROW EXECUTE FUNCTION prevent_frozen_exam_form_changes()`

<a id="exam-form-item"></a>
## exam_form_item

**Aktif** — Versi soal dan posisinya dalam form.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| form_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| question_version_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| section_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| position | integer | Tidak | — | Field position pada exam_form_item; tipe/batas dijaga definisi di bawah. |
| option_order | jsonb | Tidak | '[]'::jsonb | JSON array kode opsi urutan snapshot. |

### Constraint

- `exam_form_item_form_id_fkey`: `FOREIGN KEY (form_id) REFERENCES exam_form(id) ON DELETE RESTRICT`
- `exam_form_item_form_id_position_key`: `UNIQUE (form_id, "position")`
- `exam_form_item_option_order_check`: `CHECK ((jsonb_typeof(option_order) = 'array'::text))`
- `exam_form_item_pkey`: `PRIMARY KEY (form_id, question_version_id)`
- `exam_form_item_position_check`: `CHECK (("position" > 0))`
- `exam_form_item_question_version_id_fkey`: `FOREIGN KEY (question_version_id) REFERENCES question_version(id) ON DELETE RESTRICT`
- `exam_form_item_section_id_fkey`: `FOREIGN KEY (section_id) REFERENCES blueprint_section(id) ON DELETE RESTRICT`

### Index

- `exam_form_item_form_id_position_key`: `CREATE UNIQUE INDEX exam_form_item_form_id_position_key ON public.exam_form_item USING btree (form_id, "position")`
- `exam_form_item_pkey`: `CREATE UNIQUE INDEX exam_form_item_pkey ON public.exam_form_item USING btree (form_id, question_version_id)`

### Trigger

- `exam_form_item_guard`: `CREATE TRIGGER exam_form_item_guard BEFORE INSERT OR UPDATE OF form_id, question_version_id, section_id ON public.exam_form_item FOR EACH ROW EXECUTE FUNCTION validate_exam_form_item()`
- `exam_form_item_immutable_guard`: `CREATE TRIGGER exam_form_item_immutable_guard BEFORE INSERT OR DELETE OR UPDATE ON public.exam_form_item FOR EACH ROW EXECUTE FUNCTION prevent_frozen_exam_form_item_changes()`
- `generated_exam_form_item_release_guard`: `CREATE TRIGGER generated_exam_form_item_release_guard BEFORE INSERT OR UPDATE OF form_id, question_version_id ON public.exam_form_item FOR EACH ROW EXECUTE FUNCTION validate_generated_exam_form_item()`

<a id="exam-form-set"></a>
## exam_form_set

**Aktif** — Kumpulan varian form dari satu versi blueprint.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| blueprint_version_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| delivery_mode | character varying(32) | Tidak | — | Field delivery_mode pada exam_form_set; tipe/batas dijaga definisi di bawah. |
| variant_count | integer | Tidak | — | Field variant_count pada exam_form_set; tipe/batas dijaga definisi di bawah. |
| composition_signature | character varying(64) | Tidak | — | Field composition_signature pada exam_form_set; tipe/batas dijaga definisi di bawah. |
| generation_seed | character varying(120) | Tidak | — | Field generation_seed pada exam_form_set; tipe/batas dijaga definisi di bawah. |
| status | character varying(24) | Tidak | 'DRAFT'::character varying | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| created_by | uuid | Tidak | — | Field created_by pada exam_form_set; tipe/batas dijaga definisi di bawah. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| published_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `exam_form_set_blueprint_version_id_fkey`: `FOREIGN KEY (blueprint_version_id) REFERENCES blueprint_version(id) ON DELETE RESTRICT`
- `exam_form_set_blueprint_version_id_generation_seed_key`: `UNIQUE (blueprint_version_id, generation_seed)`
- `exam_form_set_check`: `CHECK (((((delivery_mode)::text = 'FIXED_FORM'::text) AND (variant_count = 1)) OR ((delivery_mode)::text = 'BALANCED_VARIANTS'::text)))`
- `exam_form_set_created_by_fkey`: `FOREIGN KEY (created_by) REFERENCES app_user(id) ON DELETE RESTRICT`
- `exam_form_set_delivery_mode_check`: `CHECK (((delivery_mode)::text = ANY ((ARRAY['FIXED_FORM'::character varying, 'BALANCED_VARIANTS'::character varying])::text[])))`
- `exam_form_set_id_blueprint_version_id_key`: `UNIQUE (id, blueprint_version_id)`
- `exam_form_set_pkey`: `PRIMARY KEY (id)`
- `exam_form_set_status_check`: `CHECK (((status)::text = ANY ((ARRAY['DRAFT'::character varying, 'PUBLISHED'::character varying])::text[])))`
- `exam_form_set_variant_count_check`: `CHECK (((variant_count >= 1) AND (variant_count <= 20)))`

### Index

- `exam_form_set_blueprint_version_id_generation_seed_key`: `CREATE UNIQUE INDEX exam_form_set_blueprint_version_id_generation_seed_key ON public.exam_form_set USING btree (blueprint_version_id, generation_seed)`
- `exam_form_set_id_blueprint_version_id_key`: `CREATE UNIQUE INDEX exam_form_set_id_blueprint_version_id_key ON public.exam_form_set USING btree (id, blueprint_version_id)`
- `exam_form_set_pkey`: `CREATE UNIQUE INDEX exam_form_set_pkey ON public.exam_form_set USING btree (id)`

### Trigger

- `exam_form_set_guard`: `CREATE TRIGGER exam_form_set_guard BEFORE DELETE OR UPDATE ON public.exam_form_set FOR EACH ROW EXECUTE FUNCTION guard_exam_form_set()`

<a id="exam-type"></a>
## exam_type

**Aktif/admin** — Jenis ujian dalam kategori; parent immutable.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| category_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| code | character varying(40) | Tidak | — | Field code pada exam_type; tipe/batas dijaga definisi di bawah. |
| name | character varying(120) | Tidak | — | Field name pada exam_type; tipe/batas dijaga definisi di bawah. |
| active | boolean | Tidak | true | Field active pada exam_type; tipe/batas dijaga definisi di bawah. |

### Constraint

- `exam_type_category_id_code_key`: `UNIQUE (category_id, code)`
- `exam_type_category_id_fkey`: `FOREIGN KEY (category_id) REFERENCES exam_category(id)`
- `exam_type_pkey`: `PRIMARY KEY (id)`

### Index

- `exam_type_category_id_code_key`: `CREATE UNIQUE INDEX exam_type_category_id_code_key ON public.exam_type USING btree (category_id, code)`
- `exam_type_pkey`: `CREATE UNIQUE INDEX exam_type_pkey ON public.exam_type USING btree (id)`

<a id="goal-configuration"></a>
## goal_configuration

**Aktif** — Target belajar harian dan mingguan per tingkat keanggotaan, terversi.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| membership_tier | character varying(24) | Tidak | — | Field membership_tier pada goal_configuration; tipe/batas dijaga definisi di bawah. |
| daily_target_questions | integer | Tidak | — | Field daily_target_questions pada goal_configuration; tipe/batas dijaga definisi di bawah. |
| weekly_target_sessions | integer | Tidak | — | Field weekly_target_sessions pada goal_configuration; tipe/batas dijaga definisi di bawah. |
| version | integer | Tidak | — | Field version pada goal_configuration; tipe/batas dijaga definisi di bawah. |
| active | boolean | Tidak | true | Field active pada goal_configuration; tipe/batas dijaga definisi di bawah. |
| effective_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| daily_target_minutes | integer | Tidak | 20 | Field daily_target_minutes pada goal_configuration; tipe/batas dijaga definisi di bawah. |

### Constraint

- `goal_configuration_daily_target_minutes_check`: `CHECK (((daily_target_minutes >= 1) AND (daily_target_minutes <= 1440)))`
- `goal_configuration_daily_target_questions_check`: `CHECK ((daily_target_questions > 0))`
- `goal_configuration_membership_tier_check`: `CHECK (((membership_tier)::text = ANY ((ARRAY['FREE'::character varying, 'PREMIUM'::character varying])::text[])))`
- `goal_configuration_membership_tier_version_key`: `UNIQUE (membership_tier, version)`
- `goal_configuration_pkey`: `PRIMARY KEY (id)`
- `goal_configuration_version_check`: `CHECK ((version > 0))`
- `goal_configuration_weekly_target_sessions_check`: `CHECK ((weekly_target_sessions > 0))`

### Index

- `goal_configuration_active_tier_idx`: `CREATE UNIQUE INDEX goal_configuration_active_tier_idx ON public.goal_configuration USING btree (membership_tier) WHERE active`
- `goal_configuration_membership_tier_version_key`: `CREATE UNIQUE INDEX goal_configuration_membership_tier_version_key ON public.goal_configuration USING btree (membership_tier, version)`
- `goal_configuration_pkey`: `CREATE UNIQUE INDEX goal_configuration_pkey ON public.goal_configuration USING btree (id)`

<a id="import-batch"></a>
## import_batch

**Aktif** — Lingkup, status dan statistik batch PDF.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| file_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| uploader_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| status | character varying(24) | Tidak | 'QUEUED'::character varying | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| metadata | jsonb | Tidak | '{}'::jsonb | JSON metadata batch dasar; data scope baru tersedia pada kolom eksplisit. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| completed_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| candidate_count | integer | Tidak | 0 | Field candidate_count pada import_batch; tipe/batas dijaga definisi di bawah. |
| valid_count | integer | Tidak | 0 | Field valid_count pada import_batch; tipe/batas dijaga definisi di bawah. |
| invalid_count | integer | Tidak | 0 | Field invalid_count pada import_batch; tipe/batas dijaga definisi di bawah. |
| updated_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| subtest_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| topic_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| source_title | character varying(180) | Ya | — | Field source_title pada import_batch; tipe/batas dijaga definisi di bawah. |
| source_year | integer | Ya | — | Field source_year pada import_batch; tipe/batas dijaga definisi di bawah. |
| page_count | integer | Ya | — | Field page_count pada import_batch; tipe/batas dijaga definisi di bawah. |
| error_code | character varying(64) | Ya | — | Field error_code pada import_batch; tipe/batas dijaga definisi di bawah. |
| question_set_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| input_format | character varying(8) | Tidak | 'PDF'::character varying | Field input_format pada import_batch; tipe/batas dijaga definisi di bawah. |
| mapping_hash | character(64) | Ya | — | Field mapping_hash pada import_batch; tipe/batas dijaga definisi di bawah. |
| usage_scope | character varying(16) | Tidak | 'BOTH'::character varying | Field usage_scope pada import_batch; tipe/batas dijaga definisi di bawah. |
| template_version_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| deleted_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| deleted_by | uuid | Ya | — | Field deleted_by pada import_batch; tipe/batas dijaga definisi di bawah. |
| delete_reason | character varying(500) | Ya | — | Field delete_reason pada import_batch; tipe/batas dijaga definisi di bawah. |
| revision | bigint | Tidak | 0 | Revision jawaban terakhir. |
| error_detail | character varying(500) | Ya | — | Field error_detail pada import_batch; tipe/batas dijaga definisi di bawah. |
| submitted_release_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |

### Constraint

- `import_batch_candidate_count_check`: `CHECK ((candidate_count >= 0))`
- `import_batch_deleted_by_fkey`: `FOREIGN KEY (deleted_by) REFERENCES app_user(id)`
- `import_batch_file_id_fkey`: `FOREIGN KEY (file_id) REFERENCES stored_file(id)`
- `import_batch_input_format_check`: `CHECK (((input_format)::text = ANY ((ARRAY['PDF'::character varying, 'XLSX'::character varying])::text[])))`
- `import_batch_invalid_count_check`: `CHECK ((invalid_count >= 0))`
- `import_batch_page_count_check`: `CHECK ((page_count > 0))`
- `import_batch_pkey`: `PRIMARY KEY (id)`
- `import_batch_question_set_id_fkey`: `FOREIGN KEY (question_set_id) REFERENCES question_set(id)`
- `import_batch_revision_check`: `CHECK ((revision >= 0))`
- `import_batch_source_year_check`: `CHECK (((source_year >= 1900) AND (source_year <= 2200)))`
- `import_batch_submitted_release_id_fkey`: `FOREIGN KEY (submitted_release_id) REFERENCES question_set_release(id)`
- `import_batch_subtest_id_fkey`: `FOREIGN KEY (subtest_id) REFERENCES subtest(id)`
- `import_batch_template_version_id_fkey`: `FOREIGN KEY (template_version_id) REFERENCES workbook_template_version(id)`
- `import_batch_topic_scope_fk`: `FOREIGN KEY (topic_id, subtest_id) REFERENCES topic(id, subtest_id)`
- `import_batch_uploader_id_fkey`: `FOREIGN KEY (uploader_id) REFERENCES app_user(id)`
- `import_batch_usage_scope_check`: `CHECK (((usage_scope)::text = ANY ((ARRAY['PRACTICE'::character varying, 'TRYOUT'::character varying, 'BOTH'::character varying])::text[])))`
- `import_batch_valid_count_check`: `CHECK ((valid_count >= 0))`
- `import_trash_metadata`: `CHECK ((((deleted_at IS NULL) AND (deleted_by IS NULL) AND (delete_reason IS NULL)) OR ((deleted_at IS NOT NULL) AND (deleted_by IS NOT NULL) AND ((length(TRIM(BOTH FROM delete_reason)) >= 1) AND (length(TRIM(BOTH FROM delete_reason)) <= 500)))))`
- `workbook_batch_scope`: `CHECK ((((input_format)::text <> 'XLSX'::text) OR ((question_set_id IS NOT NULL) AND (subtest_id IS NULL) AND (topic_id IS NULL) AND (mapping_hash IS NOT NULL))))`
- `workbook_source_year_fk`: `FOREIGN KEY (question_set_id, source_year) REFERENCES question_set(id, source_year)`

### Index

- `import_active_history_idx`: `CREATE INDEX import_active_history_idx ON public.import_batch USING btree (created_at DESC, id DESC) WHERE (deleted_at IS NULL)`
- `import_batch_pkey`: `CREATE UNIQUE INDEX import_batch_pkey ON public.import_batch USING btree (id)`
- `import_batch_status_created_idx`: `CREATE INDEX import_batch_status_created_idx ON public.import_batch USING btree (status, created_at)`
- `import_batch_submitted_release_idx`: `CREATE INDEX import_batch_submitted_release_idx ON public.import_batch USING btree (submitted_release_id) WHERE (submitted_release_id IS NOT NULL)`
- `import_trash_history_idx`: `CREATE INDEX import_trash_history_idx ON public.import_batch USING btree (deleted_at DESC, id DESC) WHERE (deleted_at IS NOT NULL)`
- `workbook_duplicate_idx`: `CREATE INDEX workbook_duplicate_idx ON public.import_batch USING btree (uploader_id, question_set_id, mapping_hash) WHERE ((input_format)::text = 'XLSX'::text)`

### Trigger

- `import_revision_guard`: `CREATE TRIGGER import_revision_guard BEFORE UPDATE ON public.import_batch FOR EACH ROW EXECUTE FUNCTION bump_import_revision()`
- `upload_pool_change_guard`: `CREATE TRIGGER upload_pool_change_guard BEFORE UPDATE OF deleted_at ON public.import_batch FOR EACH ROW EXECUTE FUNCTION lock_upload_pool_change()`

<a id="import-candidate"></a>
## import_candidate

**Aktif** — Ekstraksi/koreksi/flag dan hubungan master.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | gen_random_uuid() | UUID identitas record. Lihat primary key. |
| batch_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| source_page | integer | Ya | — | Field source_page pada import_candidate; tipe/batas dijaga definisi di bawah. |
| source_item_no | integer | Tidak | — | Field source_item_no pada import_candidate; tipe/batas dijaga definisi di bawah. |
| extracted_content | jsonb | Tidak | — | Konten asli hasil parser/OCR. |
| validation_errors | jsonb | Tidak | '[]'::jsonb | JSON array kode kekurangan kandidat. |
| resolved_question_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| draft_content | jsonb | Ya | — | Koreksi kandidat, terpisah dari ekstraksi asli. |
| sheet_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| source_row | integer | Ya | — | Field source_row pada import_candidate; tipe/batas dijaga definisi di bawah. |
| source_item_code | character varying(80) | Ya | — | Field source_item_code pada import_candidate; tipe/batas dijaga definisi di bawah. |
| topic_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| difficulty | character varying(16) | Ya | — | Field difficulty pada import_candidate; tipe/batas dijaga definisi di bawah. |
| expected_version_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| resolved_version_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |

### Constraint

- `candidate_location`: `CHECK ((((sheet_id IS NULL) AND (source_page IS NOT NULL) AND (source_row IS NULL)) OR ((sheet_id IS NOT NULL) AND (source_page IS NULL) AND (source_row IS NOT NULL) AND (source_item_code IS NOT NULL))))`
- `candidate_resolved_question_required`: `CHECK (((resolved_version_id IS NULL) OR (resolved_question_id IS NOT NULL)))`
- `candidate_resolved_version_fk`: `FOREIGN KEY (resolved_version_id, resolved_question_id) REFERENCES question_version(id, question_id)`
- `candidate_sheet_batch_fk`: `FOREIGN KEY (sheet_id, batch_id) REFERENCES import_sheet(id, batch_id)`
- `import_candidate_batch_id_fkey`: `FOREIGN KEY (batch_id) REFERENCES import_batch(id) ON DELETE CASCADE`
- `import_candidate_batch_id_source_page_source_item_no_key`: `UNIQUE (batch_id, source_page, source_item_no)`
- `import_candidate_difficulty_check`: `CHECK (((difficulty)::text = ANY ((ARRAY['EASY'::character varying, 'MEDIUM'::character varying, 'HARD'::character varying])::text[])))`
- `import_candidate_expected_version_id_fkey`: `FOREIGN KEY (expected_version_id) REFERENCES question_version(id)`
- `import_candidate_pkey`: `PRIMARY KEY (id)`
- `import_candidate_resolved_question_id_fkey`: `FOREIGN KEY (resolved_question_id) REFERENCES question(id) ON DELETE SET NULL`
- `import_candidate_source_item_no_check`: `CHECK ((source_item_no > 0))`
- `import_candidate_source_page_check`: `CHECK ((source_page > 0))`
- `import_candidate_source_row_check`: `CHECK ((source_row >= 2))`
- `import_candidate_topic_id_fkey`: `FOREIGN KEY (topic_id) REFERENCES topic(id)`

### Index

- `candidate_resolved_question_trash_idx`: `CREATE INDEX candidate_resolved_question_trash_idx ON public.import_candidate USING btree (resolved_question_id, batch_id) WHERE (resolved_question_id IS NOT NULL)`
- `candidate_review_filter_idx`: `CREATE INDEX candidate_review_filter_idx ON public.import_candidate USING btree (batch_id, sheet_id, ((validation_errors = '[]'::jsonb)), ((resolved_question_id IS NOT NULL)))`
- `candidate_sheet_row_unique`: `CREATE UNIQUE INDEX candidate_sheet_row_unique ON public.import_candidate USING btree (sheet_id, source_row) WHERE (sheet_id IS NOT NULL)`
- `import_candidate_batch_id_source_page_source_item_no_key`: `CREATE UNIQUE INDEX import_candidate_batch_id_source_page_source_item_no_key ON public.import_candidate USING btree (batch_id, source_page, source_item_no)`
- `import_candidate_batch_idx`: `CREATE INDEX import_candidate_batch_idx ON public.import_candidate USING btree (batch_id, source_page, source_item_no)`
- `import_candidate_pkey`: `CREATE UNIQUE INDEX import_candidate_pkey ON public.import_candidate USING btree (id)`

### Trigger

- `workbook_candidate_scope_guard`: `CREATE TRIGGER workbook_candidate_scope_guard BEFORE INSERT OR UPDATE ON public.import_candidate FOR EACH ROW EXECUTE FUNCTION validate_workbook_candidate_scope()`

<a id="import-candidate-asset"></a>
## import_candidate_asset

**Aktif** — Referensi gambar file privat ke kandidat, bagian soal/opsi/pembahasan dan urutannya.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| candidate_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| file_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| target | character varying(16) | Tidak | — | Field target pada import_candidate_asset; tipe/batas dijaga definisi di bawah. Lihat primary key. |
| option_code | character varying(1) | Ya | — | Field option_code pada import_candidate_asset; tipe/batas dijaga definisi di bawah. |
| position | integer | Tidak | — | Field position pada import_candidate_asset; tipe/batas dijaga definisi di bawah. Lihat primary key. |

### Constraint

- `import_candidate_asset_candidate_id_fkey`: `FOREIGN KEY (candidate_id) REFERENCES import_candidate(id)`
- `import_candidate_asset_check`: `CHECK (((((target)::text = 'OPTION'::text) AND ((option_code)::text = ANY ((ARRAY['A'::character varying, 'B'::character varying, 'C'::character varying, 'D'::character varying, 'E'::character varying])::text[]))) OR (((target)::text <> 'OPTION'::text) AND (option_code IS NULL))))`
- `import_candidate_asset_file_id_fkey`: `FOREIGN KEY (file_id) REFERENCES stored_file(id)`
- `import_candidate_asset_pkey`: `PRIMARY KEY (candidate_id, file_id, target, "position")`
- `import_candidate_asset_position_check`: `CHECK (("position" >= 0))`
- `import_candidate_asset_target_check`: `CHECK (((target)::text = ANY ((ARRAY['STEM'::character varying, 'OPTION'::character varying, 'EXPLANATION'::character varying])::text[])))`

### Index

- `candidate_asset_file_idx`: `CREATE INDEX candidate_asset_file_idx ON public.import_candidate_asset USING btree (file_id)`
- `import_candidate_asset_pkey`: `CREATE UNIQUE INDEX import_candidate_asset_pkey ON public.import_candidate_asset USING btree (candidate_id, file_id, target, "position")`

<a id="import-sheet"></a>
## import_sheet

**Aktif** — Pemetaan sheet XLSX ke subtes, urutan dan status staging.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | gen_random_uuid() | UUID identitas record. Lihat primary key. |
| batch_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| subtest_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| sheet_name | character varying(31) | Tidak | — | Field sheet_name pada import_sheet; tipe/batas dijaga definisi di bawah. |
| sheet_index | integer | Ya | — | Field sheet_index pada import_sheet; tipe/batas dijaga definisi di bawah. |
| status | character varying(24) | Tidak | 'QUEUED'::character varying | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| candidate_count | integer | Tidak | 0 | Field candidate_count pada import_sheet; tipe/batas dijaga definisi di bawah. |

### Constraint

- `import_sheet_batch_id_fkey`: `FOREIGN KEY (batch_id) REFERENCES import_batch(id)`
- `import_sheet_batch_id_sheet_name_key`: `UNIQUE (batch_id, sheet_name)`
- `import_sheet_batch_id_subtest_id_key`: `UNIQUE (batch_id, subtest_id)`
- `import_sheet_id_batch_id_key`: `UNIQUE (id, batch_id)`
- `import_sheet_pkey`: `PRIMARY KEY (id)`
- `import_sheet_sheet_index_check`: `CHECK ((sheet_index >= 0))`
- `import_sheet_status_check`: `CHECK (((status)::text = ANY ((ARRAY['QUEUED'::character varying, 'READY'::character varying, 'NEEDS_INPUT'::character varying, 'FAILED'::character varying])::text[])))`
- `import_sheet_subtest_id_fkey`: `FOREIGN KEY (subtest_id) REFERENCES subtest(id)`

### Index

- `import_sheet_batch_id_sheet_name_key`: `CREATE UNIQUE INDEX import_sheet_batch_id_sheet_name_key ON public.import_sheet USING btree (batch_id, sheet_name)`
- `import_sheet_batch_id_subtest_id_key`: `CREATE UNIQUE INDEX import_sheet_batch_id_subtest_id_key ON public.import_sheet USING btree (batch_id, subtest_id)`
- `import_sheet_id_batch_id_key`: `CREATE UNIQUE INDEX import_sheet_id_batch_id_key ON public.import_sheet USING btree (id, batch_id)`
- `import_sheet_pkey`: `CREATE UNIQUE INDEX import_sheet_pkey ON public.import_sheet USING btree (id)`

### Trigger

- `import_sheet_scope_guard`: `CREATE TRIGGER import_sheet_scope_guard BEFORE INSERT OR UPDATE OF batch_id, subtest_id ON public.import_sheet FOR EACH ROW EXECUTE FUNCTION validate_import_sheet_scope()`

<a id="initial-assessment-item"></a>
## initial_assessment_item

**Aktif** — Dua belas soal tetap dalam satu versi asesmen.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| assessment_version_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| position | integer | Tidak | — | Field position pada initial_assessment_item; tipe/batas dijaga definisi di bawah. Lihat primary key. |
| question_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| question_version_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| section_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |

### Constraint

- `initial_assessment_item_assessment_version_id_fkey`: `FOREIGN KEY (assessment_version_id) REFERENCES initial_assessment_version(id) ON DELETE CASCADE`
- `initial_assessment_item_assessment_version_id_question_id_key`: `UNIQUE (assessment_version_id, question_id)`
- `initial_assessment_item_pkey`: `PRIMARY KEY (assessment_version_id, "position")`
- `initial_assessment_item_position_check`: `CHECK ((("position" >= 1) AND ("position" <= 12)))`
- `initial_assessment_item_question_id_fkey`: `FOREIGN KEY (question_id) REFERENCES question(id)`
- `initial_assessment_item_question_version_id_fkey`: `FOREIGN KEY (question_version_id) REFERENCES question_version(id)`
- `initial_assessment_item_section_id_fkey`: `FOREIGN KEY (section_id) REFERENCES blueprint_section(id)`

### Index

- `initial_assessment_item_assessment_version_id_question_id_key`: `CREATE UNIQUE INDEX initial_assessment_item_assessment_version_id_question_id_key ON public.initial_assessment_item USING btree (assessment_version_id, question_id)`
- `initial_assessment_item_pkey`: `CREATE UNIQUE INDEX initial_assessment_item_pkey ON public.initial_assessment_item USING btree (assessment_version_id, "position")`

<a id="initial-assessment-track"></a>
## initial_assessment_track

**Aktif** — Identitas asesmen awal per jenis ujian.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| exam_type_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| code | character varying(80) | Tidak | — | Field code pada initial_assessment_track; tipe/batas dijaga definisi di bawah. |
| title | character varying(180) | Tidak | — | Field title pada initial_assessment_track; tipe/batas dijaga definisi di bawah. |
| active | boolean | Tidak | true | Field active pada initial_assessment_track; tipe/batas dijaga definisi di bawah. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `initial_assessment_track_code_key`: `UNIQUE (code)`
- `initial_assessment_track_exam_type_id_fkey`: `FOREIGN KEY (exam_type_id) REFERENCES exam_type(id) ON DELETE RESTRICT`
- `initial_assessment_track_exam_type_id_key`: `UNIQUE (exam_type_id)`
- `initial_assessment_track_pkey`: `PRIMARY KEY (id)`

### Index

- `initial_assessment_track_code_key`: `CREATE UNIQUE INDEX initial_assessment_track_code_key ON public.initial_assessment_track USING btree (code)`
- `initial_assessment_track_exam_type_id_key`: `CREATE UNIQUE INDEX initial_assessment_track_exam_type_id_key ON public.initial_assessment_track USING btree (exam_type_id)`
- `initial_assessment_track_pkey`: `CREATE UNIQUE INDEX initial_assessment_track_pkey ON public.initial_assessment_track USING btree (id)`

<a id="initial-assessment-version"></a>
## initial_assessment_version

**Aktif** — Versi asesmen: durasi, aturan nilai, dan status terbit.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| version | integer | Tidak | — | Field version pada initial_assessment_version; tipe/batas dijaga definisi di bawah. |
| title | character varying(180) | Tidak | — | Field title pada initial_assessment_version; tipe/batas dijaga definisi di bawah. |
| duration_seconds | integer | Tidak | — | Field duration_seconds pada initial_assessment_version; tipe/batas dijaga definisi di bawah. |
| scoring_policy_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| blueprint_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| blueprint_version_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| status | character varying(24) | Tidak | 'DRAFT'::character varying | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| revision | bigint | Tidak | 0 | Revision jawaban terakhir. |
| published_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| created_by | uuid | Tidak | — | Field created_by pada initial_assessment_version; tipe/batas dijaga definisi di bawah. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| track_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |

### Constraint

- `initial_assessment_track_version_key`: `UNIQUE (track_id, version)`
- `initial_assessment_version_blueprint_id_fkey`: `FOREIGN KEY (blueprint_id) REFERENCES blueprint(id)`
- `initial_assessment_version_blueprint_id_key`: `UNIQUE (blueprint_id)`
- `initial_assessment_version_blueprint_version_id_fkey`: `FOREIGN KEY (blueprint_version_id) REFERENCES blueprint_version(id)`
- `initial_assessment_version_blueprint_version_id_key`: `UNIQUE (blueprint_version_id)`
- `initial_assessment_version_created_by_fkey`: `FOREIGN KEY (created_by) REFERENCES app_user(id)`
- `initial_assessment_version_duration_seconds_check`: `CHECK (((duration_seconds >= 60) AND (duration_seconds <= 86400)))`
- `initial_assessment_version_pkey`: `PRIMARY KEY (id)`
- `initial_assessment_version_scoring_policy_id_fkey`: `FOREIGN KEY (scoring_policy_id) REFERENCES scoring_policy(id)`
- `initial_assessment_version_status_check`: `CHECK (((status)::text = ANY ((ARRAY['DRAFT'::character varying, 'ACTIVE'::character varying, 'ARCHIVED'::character varying])::text[])))`
- `initial_assessment_version_track_fk`: `FOREIGN KEY (track_id) REFERENCES initial_assessment_track(id) ON DELETE RESTRICT`
- `initial_assessment_version_version_check`: `CHECK ((version > 0))`

### Index

- `initial_assessment_one_active_per_track_idx`: `CREATE UNIQUE INDEX initial_assessment_one_active_per_track_idx ON public.initial_assessment_version USING btree (track_id) WHERE ((status)::text = 'ACTIVE'::text)`
- `initial_assessment_track_version_key`: `CREATE UNIQUE INDEX initial_assessment_track_version_key ON public.initial_assessment_version USING btree (track_id, version)`
- `initial_assessment_version_blueprint_id_key`: `CREATE UNIQUE INDEX initial_assessment_version_blueprint_id_key ON public.initial_assessment_version USING btree (blueprint_id)`
- `initial_assessment_version_blueprint_version_id_key`: `CREATE UNIQUE INDEX initial_assessment_version_blueprint_version_id_key ON public.initial_assessment_version USING btree (blueprint_version_id)`
- `initial_assessment_version_pkey`: `CREATE UNIQUE INDEX initial_assessment_version_pkey ON public.initial_assessment_version USING btree (id)`

<a id="job"></a>
## job

**Aktif** — Antrean persisten dengan dedup/retry/lease token.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| type | character varying(80) | Tidak | — | Field type pada job; tipe/batas dijaga definisi di bawah. |
| dedup_key | character varying(180) | Tidak | — | Field dedup_key pada job; tipe/batas dijaga definisi di bawah. |
| payload | jsonb | Tidak | '{}'::jsonb | JSON dispatcher job; hanya ID resource terkait. |
| status | character varying(24) | Tidak | 'QUEUED'::character varying | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| run_after | timestamp with time zone | Tidak | now() | Field run_after pada job; tipe/batas dijaga definisi di bawah. |
| lease_owner | character varying(120) | Ya | — | Field lease_owner pada job; tipe/batas dijaga definisi di bawah. |
| lease_until | timestamp with time zone | Ya | — | Batas waktu kepemilikan job. |
| retry_count | integer | Tidak | 0 | Jumlah claim/percobaan yang sudah dilakukan. |
| max_attempts | integer | Tidak | 5 | Batas default lima claim. |
| last_error | text | Ya | — | Kode/kelas error tersensor; stack trace pada log. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| lease_token | uuid | Ya | — | UUID identitas claim saat ini untuk menolak worker lama. |

### Constraint

- `job_dedup_key_key`: `UNIQUE (dedup_key)`
- `job_pkey`: `PRIMARY KEY (id)`

### Index

- `job_claim_idx`: `CREATE INDEX job_claim_idx ON public.job USING btree (status, run_after, lease_until)`
- `job_dedup_key_key`: `CREATE UNIQUE INDEX job_dedup_key_key ON public.job USING btree (dedup_key)`
- `job_pkey`: `CREATE UNIQUE INDEX job_pkey ON public.job USING btree (id)`

<a id="leaderboard-cohort"></a>
## leaderboard_cohort

**Aktif** — Event atau kelompok peringkat beserta jadwal dan aturannya.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | gen_random_uuid() | UUID identitas record. Lihat primary key. |
| form_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| scoring_policy_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| period_start | timestamp with time zone | Tidak | — | Field period_start pada leaderboard_cohort; tipe/batas dijaga definisi di bawah. |
| period_end | timestamp with time zone | Tidak | — | Field period_end pada leaderboard_cohort; tipe/batas dijaga definisi di bawah. |
| attempt_policy | character varying(32) | Tidak | — | Field attempt_policy pada leaderboard_cohort; tipe/batas dijaga definisi di bawah. |
| status | character varying(24) | Tidak | 'DRAFT'::character varying | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| cohort_type | character varying(24) | Tidak | 'EVENT'::character varying | Field cohort_type pada leaderboard_cohort; tipe/batas dijaga definisi di bawah. |
| code | character varying(80) | Ya | — | Field code pada leaderboard_cohort; tipe/batas dijaga definisi di bawah. |
| title | character varying(180) | Ya | — | Field title pada leaderboard_cohort; tipe/batas dijaga definisi di bawah. |
| registration_start | timestamp with time zone | Ya | — | Field registration_start pada leaderboard_cohort; tipe/batas dijaga definisi di bawah. |
| registration_end | timestamp with time zone | Ya | — | Field registration_end pada leaderboard_cohort; tipe/batas dijaga definisi di bawah. |
| attempt_start | timestamp with time zone | Ya | — | Field attempt_start pada leaderboard_cohort; tipe/batas dijaga definisi di bawah. |
| attempt_end | timestamp with time zone | Ya | — | Field attempt_end pada leaderboard_cohort; tipe/batas dijaga definisi di bawah. |
| publication_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| event_status | character varying(24) | Tidak | 'DRAFT'::character varying | Field event_status pada leaderboard_cohort; tipe/batas dijaga definisi di bawah. |
| maximum_attempts | integer | Tidak | 1 | Field maximum_attempts pada leaderboard_cohort; tipe/batas dijaga definisi di bawah. |
| ranking_policy_version | character varying(80) | Tidak | 'EVENT_RANK_V1'::character varying | Field ranking_policy_version pada leaderboard_cohort; tipe/batas dijaga definisi di bawah. |
| last_calculated_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| published_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| form_set_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |

### Constraint

- `leaderboard_cohort_check`: `CHECK ((period_end > period_start))`
- `leaderboard_cohort_cohort_type_check`: `CHECK (((cohort_type)::text = ANY ((ARRAY['EVENT'::character varying, 'WEEKLY_PERFORMANCE'::character varying, 'WEEKLY_CHALLENGE'::character varying])::text[])))`
- `leaderboard_cohort_event_status_check`: `CHECK (((event_status)::text = ANY ((ARRAY['DRAFT'::character varying, 'OPEN'::character varying, 'CLOSED'::character varying, 'REVIEWING'::character varying, 'PUBLISHED'::character varying, 'ARCHIVED'::character varying])::text[])))`
- `leaderboard_cohort_form_id_fkey`: `FOREIGN KEY (form_id) REFERENCES exam_form(id) ON DELETE RESTRICT`
- `leaderboard_cohort_form_id_scoring_policy_id_period_start_p_key`: `UNIQUE (form_id, scoring_policy_id, period_start, period_end, attempt_policy)`
- `leaderboard_cohort_form_set_id_fkey`: `FOREIGN KEY (form_set_id) REFERENCES exam_form_set(id) ON DELETE RESTRICT`
- `leaderboard_cohort_maximum_attempts_check`: `CHECK ((maximum_attempts = 1))`
- `leaderboard_cohort_pkey`: `PRIMARY KEY (id)`
- `leaderboard_cohort_scoring_policy_id_fkey`: `FOREIGN KEY (scoring_policy_id) REFERENCES scoring_policy(id) ON DELETE RESTRICT`
- `leaderboard_event_windows_check`: `CHECK ((((cohort_type)::text <> 'EVENT'::text) OR (registration_start IS NULL) OR (registration_end IS NULL) OR (attempt_start IS NULL) OR (attempt_end IS NULL) OR (publication_at IS NULL) OR ((registration_start < registration_end) AND (registration_end <= attempt_end) AND (attempt_start < attempt_end) AND (attempt_end <= publication_at))))`

### Index

- `leaderboard_cohort_code_idx`: `CREATE UNIQUE INDEX leaderboard_cohort_code_idx ON public.leaderboard_cohort USING btree (code) WHERE (code IS NOT NULL)`
- `leaderboard_cohort_form_id_scoring_policy_id_period_start_p_key`: `CREATE UNIQUE INDEX leaderboard_cohort_form_id_scoring_policy_id_period_start_p_key ON public.leaderboard_cohort USING btree (form_id, scoring_policy_id, period_start, period_end, attempt_policy)`
- `leaderboard_cohort_pkey`: `CREATE UNIQUE INDEX leaderboard_cohort_pkey ON public.leaderboard_cohort USING btree (id)`
- `leaderboard_visible_period_idx`: `CREATE INDEX leaderboard_visible_period_idx ON public.leaderboard_cohort USING btree (period_start DESC, id) WHERE ((status)::text = 'ACTIVE'::text)`

### Trigger

- `competitive_cohort_form_guard`: `CREATE TRIGGER competitive_cohort_form_guard BEFORE INSERT OR UPDATE OF cohort_type, form_id, form_set_id ON public.leaderboard_cohort FOR EACH ROW EXECUTE FUNCTION validate_competitive_cohort_forms()`

<a id="leaderboard-entry"></a>
## leaderboard_entry

**Aktif** — Hasil dan peringkat peserta.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| cohort_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| user_id | uuid | Tidak | — | FK pemilik/pengguna. Lihat primary key. |
| score_run_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| rank | integer | Tidak | — | Field rank pada leaderboard_entry; tipe/batas dijaga definisi di bawah. |
| display_name_snapshot | character varying(120) | Tidak | — | Field display_name_snapshot pada leaderboard_entry; tipe/batas dijaga definisi di bawah. |
| tie_break_data | jsonb | Tidak | '{}'::jsonb | Field tie_break_data pada leaderboard_entry; tipe/batas dijaga definisi di bawah. |
| updated_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| total_score_snapshot | numeric(12,4) | Ya | — | Field total_score_snapshot pada leaderboard_entry; tipe/batas dijaga definisi di bawah. |
| correct_count_snapshot | integer | Ya | — | Field correct_count_snapshot pada leaderboard_entry; tipe/batas dijaga definisi di bawah. |
| effective_duration_seconds | bigint | Ya | — | Field effective_duration_seconds pada leaderboard_entry; tipe/batas dijaga definisi di bawah. |
| integrity_status | character varying(24) | Tidak | 'APPROVED'::character varying | Field integrity_status pada leaderboard_entry; tipe/batas dijaga definisi di bawah. |
| ranking_policy_version | character varying(80) | Tidak | 'LEGACY'::character varying | Field ranking_policy_version pada leaderboard_entry; tipe/batas dijaga definisi di bawah. |
| published_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| target_kind_snapshot | character varying(32) | Ya | — | Field target_kind_snapshot pada leaderboard_entry; tipe/batas dijaga definisi di bawah. |
| target_institution_snapshot | character varying(180) | Ya | — | Field target_institution_snapshot pada leaderboard_entry; tipe/batas dijaga definisi di bawah. |
| target_program_snapshot | character varying(180) | Ya | — | Field target_program_snapshot pada leaderboard_entry; tipe/batas dijaga definisi di bawah. |

### Constraint

- `leaderboard_entry_cohort_id_fkey`: `FOREIGN KEY (cohort_id) REFERENCES leaderboard_cohort(id) ON DELETE RESTRICT`
- `leaderboard_entry_integrity_status_check`: `CHECK (((integrity_status)::text = ANY ((ARRAY['PENDING'::character varying, 'APPROVED'::character varying, 'DISQUALIFIED'::character varying])::text[])))`
- `leaderboard_entry_pkey`: `PRIMARY KEY (cohort_id, user_id)`
- `leaderboard_entry_rank_check`: `CHECK ((rank > 0))`
- `leaderboard_entry_score_run_id_fkey`: `FOREIGN KEY (score_run_id) REFERENCES score_run(id) ON DELETE RESTRICT`
- `leaderboard_entry_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE RESTRICT`

### Index

- `leaderboard_entry_pkey`: `CREATE UNIQUE INDEX leaderboard_entry_pkey ON public.leaderboard_entry USING btree (cohort_id, user_id)`
- `leaderboard_entry_rank_idx`: `CREATE INDEX leaderboard_entry_rank_idx ON public.leaderboard_entry USING btree (cohort_id, rank)`
- `leaderboard_entry_scope_idx`: `CREATE INDEX leaderboard_entry_scope_idx ON public.leaderboard_entry USING btree (cohort_id, target_kind_snapshot, target_institution_snapshot, target_program_snapshot, rank)`

### Trigger

- `leaderboard_entry_integrity_guard`: `CREATE TRIGGER leaderboard_entry_integrity_guard BEFORE INSERT OR UPDATE OF cohort_id, user_id, score_run_id ON public.leaderboard_entry FOR EACH ROW EXECUTE FUNCTION validate_leaderboard_entry()`

<a id="leaderboard-form-assignment"></a>
## leaderboard_form_assignment

**Aktif** — Varian form yang ditetapkan untuk tiap peserta tantangan.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| cohort_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| user_id | uuid | Tidak | — | FK pemilik/pengguna. Lihat primary key. |
| form_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| assigned_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `leaderboard_form_assignment_cohort_id_fkey`: `FOREIGN KEY (cohort_id) REFERENCES leaderboard_cohort(id) ON DELETE RESTRICT`
- `leaderboard_form_assignment_form_id_fkey`: `FOREIGN KEY (form_id) REFERENCES exam_form(id) ON DELETE RESTRICT`
- `leaderboard_form_assignment_pkey`: `PRIMARY KEY (cohort_id, user_id)`
- `leaderboard_form_assignment_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE RESTRICT`

### Index

- `leaderboard_form_assignment_form_idx`: `CREATE INDEX leaderboard_form_assignment_form_idx ON public.leaderboard_form_assignment USING btree (cohort_id, form_id)`
- `leaderboard_form_assignment_pkey`: `CREATE UNIQUE INDEX leaderboard_form_assignment_pkey ON public.leaderboard_form_assignment USING btree (cohort_id, user_id)`

<a id="leaderboard-integrity-review"></a>
## leaderboard_integrity_review

**Aktif** — Keputusan pemeriksaan integritas peserta.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| cohort_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| user_id | uuid | Tidak | — | FK pemilik/pengguna. Lihat primary key. |
| attempt_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| violation_count | integer | Tidak | 0 | Field violation_count pada leaderboard_integrity_review; tipe/batas dijaga definisi di bawah. |
| suspicious_duration | boolean | Tidak | false | Field suspicious_duration pada leaderboard_integrity_review; tipe/batas dijaga definisi di bawah. |
| risk_level | character varying(16) | Tidak | 'LOW'::character varying | Field risk_level pada leaderboard_integrity_review; tipe/batas dijaga definisi di bawah. |
| decision | character varying(24) | Tidak | 'PENDING'::character varying | Field decision pada leaderboard_integrity_review; tipe/batas dijaga definisi di bawah. |
| reason | character varying(500) | Ya | — | Field reason pada leaderboard_integrity_review; tipe/batas dijaga definisi di bawah. |
| reviewed_by | uuid | Ya | — | Field reviewed_by pada leaderboard_integrity_review; tipe/batas dijaga definisi di bawah. |
| reviewed_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `leaderboard_integrity_review_attempt_id_fkey`: `FOREIGN KEY (attempt_id) REFERENCES attempt(id) ON DELETE RESTRICT`
- `leaderboard_integrity_review_attempt_id_key`: `UNIQUE (attempt_id)`
- `leaderboard_integrity_review_cohort_id_fkey`: `FOREIGN KEY (cohort_id) REFERENCES leaderboard_cohort(id) ON DELETE RESTRICT`
- `leaderboard_integrity_review_decision_check`: `CHECK (((decision)::text = ANY ((ARRAY['PENDING'::character varying, 'APPROVED'::character varying, 'DISQUALIFIED'::character varying])::text[])))`
- `leaderboard_integrity_review_pkey`: `PRIMARY KEY (cohort_id, user_id)`
- `leaderboard_integrity_review_reviewed_by_fkey`: `FOREIGN KEY (reviewed_by) REFERENCES app_user(id) ON DELETE RESTRICT`
- `leaderboard_integrity_review_risk_level_check`: `CHECK (((risk_level)::text = ANY ((ARRAY['LOW'::character varying, 'MEDIUM'::character varying, 'HIGH'::character varying])::text[])))`
- `leaderboard_integrity_review_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE RESTRICT`

### Index

- `leaderboard_integrity_review_attempt_id_key`: `CREATE UNIQUE INDEX leaderboard_integrity_review_attempt_id_key ON public.leaderboard_integrity_review USING btree (attempt_id)`
- `leaderboard_integrity_review_pkey`: `CREATE UNIQUE INDEX leaderboard_integrity_review_pkey ON public.leaderboard_integrity_review USING btree (cohort_id, user_id)`

<a id="leaderboard-participant"></a>
## leaderboard_participant

**Aktif** — Pendaftaran peserta event dan sesi yang dipakai.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| cohort_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| user_id | uuid | Tidak | — | FK pemilik/pengguna. Lihat primary key. |
| status | character varying(24) | Tidak | 'REGISTERED'::character varying | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| attempt_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| registered_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| disqualification_reason | character varying(500) | Ya | — | Field disqualification_reason pada leaderboard_participant; tipe/batas dijaga definisi di bawah. |
| reviewed_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| reviewed_by | uuid | Ya | — | Field reviewed_by pada leaderboard_participant; tipe/batas dijaga definisi di bawah. |

### Constraint

- `leaderboard_participant_attempt_id_fkey`: `FOREIGN KEY (attempt_id) REFERENCES attempt(id) ON DELETE RESTRICT`
- `leaderboard_participant_cohort_id_attempt_id_key`: `UNIQUE (cohort_id, attempt_id)`
- `leaderboard_participant_cohort_id_fkey`: `FOREIGN KEY (cohort_id) REFERENCES leaderboard_cohort(id) ON DELETE RESTRICT`
- `leaderboard_participant_pkey`: `PRIMARY KEY (cohort_id, user_id)`
- `leaderboard_participant_reviewed_by_fkey`: `FOREIGN KEY (reviewed_by) REFERENCES app_user(id) ON DELETE RESTRICT`
- `leaderboard_participant_status_check`: `CHECK (((status)::text = ANY ((ARRAY['REGISTERED'::character varying, 'STARTED'::character varying, 'FINISHED'::character varying, 'WITHDRAWN'::character varying, 'DISQUALIFIED'::character varying])::text[])))`
- `leaderboard_participant_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE RESTRICT`

### Index

- `leaderboard_participant_cohort_id_attempt_id_key`: `CREATE UNIQUE INDEX leaderboard_participant_cohort_id_attempt_id_key ON public.leaderboard_participant USING btree (cohort_id, attempt_id)`
- `leaderboard_participant_pkey`: `CREATE UNIQUE INDEX leaderboard_participant_pkey ON public.leaderboard_participant USING btree (cohort_id, user_id)`
- `leaderboard_participant_status_idx`: `CREATE INDEX leaderboard_participant_status_idx ON public.leaderboard_participant USING btree (cohort_id, status)`

<a id="leaderboard-snapshot-entry"></a>
## leaderboard_snapshot_entry

**Aktif** — Peringkat dan skor peserta pada satu pembanding.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| snapshot_run_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| user_id | uuid | Tidak | — | FK pemilik/pengguna. Lihat primary key. |
| rank | integer | Tidak | — | Field rank pada leaderboard_snapshot_entry; tipe/batas dijaga definisi di bawah. |
| total_score | numeric(12,4) | Tidak | — | Field total_score pada leaderboard_snapshot_entry; tipe/batas dijaga definisi di bawah. |

### Constraint

- `leaderboard_snapshot_entry_pkey`: `PRIMARY KEY (snapshot_run_id, user_id)`
- `leaderboard_snapshot_entry_rank_check`: `CHECK ((rank > 0))`
- `leaderboard_snapshot_entry_snapshot_run_id_fkey`: `FOREIGN KEY (snapshot_run_id) REFERENCES leaderboard_snapshot_run(id) ON DELETE CASCADE`
- `leaderboard_snapshot_entry_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE RESTRICT`

### Index

- `leaderboard_snapshot_entry_pkey`: `CREATE UNIQUE INDEX leaderboard_snapshot_entry_pkey ON public.leaderboard_snapshot_entry USING btree (snapshot_run_id, user_id)`
- `leaderboard_snapshot_entry_user_idx`: `CREATE INDEX leaderboard_snapshot_entry_user_idx ON public.leaderboard_snapshot_entry USING btree (user_id, snapshot_run_id)`

<a id="leaderboard-snapshot-run"></a>
## leaderboard_snapshot_run

**Aktif** — Satu pengambilan pembanding peringkat per hari WIB.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| cohort_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| comparison_period | date | Tidak | — | Field comparison_period pada leaderboard_snapshot_run; tipe/batas dijaga definisi di bawah. |
| comparison_at | timestamp with time zone | Tidak | — | Timestamp lifecycle sesuai konteks tabel. |
| ranking_policy_version | character varying(80) | Tidak | — | Field ranking_policy_version pada leaderboard_snapshot_run; tipe/batas dijaga definisi di bawah. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `leaderboard_snapshot_run_cohort_id_comparison_period_key`: `UNIQUE (cohort_id, comparison_period)`
- `leaderboard_snapshot_run_cohort_id_fkey`: `FOREIGN KEY (cohort_id) REFERENCES leaderboard_cohort(id) ON DELETE CASCADE`
- `leaderboard_snapshot_run_pkey`: `PRIMARY KEY (id)`

### Index

- `leaderboard_snapshot_run_cohort_id_comparison_period_key`: `CREATE UNIQUE INDEX leaderboard_snapshot_run_cohort_id_comparison_period_key ON public.leaderboard_snapshot_run USING btree (cohort_id, comparison_period)`
- `leaderboard_snapshot_run_pkey`: `CREATE UNIQUE INDEX leaderboard_snapshot_run_pkey ON public.leaderboard_snapshot_run USING btree (id)`

<a id="oauth-account"></a>
## oauth_account

**Aktif** — Relasi provider-subject ke akun.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| user_id | uuid | Tidak | — | FK pemilik/pengguna. |
| provider | character varying(40) | Tidak | — | Field provider pada oauth_account; tipe/batas dijaga definisi di bawah. Lihat primary key. |
| provider_subject | character varying(255) | Tidak | — | Subject stabil provider OAuth; bagian primary key bersama provider. Lihat primary key. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `oauth_account_pkey`: `PRIMARY KEY (provider, provider_subject)`
- `oauth_account_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id)`
- `oauth_account_user_id_provider_key`: `UNIQUE (user_id, provider)`

### Index

- `oauth_account_pkey`: `CREATE UNIQUE INDEX oauth_account_pkey ON public.oauth_account USING btree (provider, provider_subject)`
- `oauth_account_user_id_provider_key`: `CREATE UNIQUE INDEX oauth_account_user_id_provider_key ON public.oauth_account USING btree (user_id, provider)`

<a id="password-reset-token"></a>
## password_reset_token

**Schema saja** — Hash/expiry token; endpoint/mail belum ada.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | gen_random_uuid() | UUID identitas record. Lihat primary key. |
| user_id | uuid | Tidak | — | FK pemilik/pengguna. |
| token_hash | character(64) | Tidak | — | Hash token sensitif, bukan token mentah. |
| expires_at | timestamp with time zone | Tidak | — | Timestamp lifecycle sesuai konteks tabel. |
| consumed_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `password_reset_token_pkey`: `PRIMARY KEY (id)`
- `password_reset_token_token_hash_key`: `UNIQUE (token_hash)`
- `password_reset_token_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE CASCADE`

### Index

- `password_reset_token_pkey`: `CREATE UNIQUE INDEX password_reset_token_pkey ON public.password_reset_token USING btree (id)`
- `password_reset_token_token_hash_key`: `CREATE UNIQUE INDEX password_reset_token_token_hash_key ON public.password_reset_token USING btree (token_hash)`
- `password_reset_user_created_idx`: `CREATE INDEX password_reset_user_created_idx ON public.password_reset_token USING btree (user_id, created_at DESC)`

<a id="payment-event"></a>
## payment_event

**Aktif** — Catatan notifikasi pembayaran yang sudah diperiksa, tanpa data rahasia.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| provider | character varying(48) | Tidak | — | Field provider pada payment_event; tipe/batas dijaga definisi di bawah. |
| provider_event_id | character varying(180) | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| order_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| amount_minor | bigint | Ya | — | Nilai uang minor unit, bukan float. |
| verified | boolean | Tidak | false | Field verified pada payment_event; tipe/batas dijaga definisi di bawah. |
| received_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| signature_status | character varying(24) | Tidak | 'UNVERIFIED'::character varying | Field signature_status pada payment_event; tipe/batas dijaga definisi di bawah. |
| payload_redacted | jsonb | Tidak | '{}'::jsonb | Field payload_redacted pada payment_event; tipe/batas dijaga definisi di bawah. |
| transaction_status | character varying(48) | Ya | — | Field transaction_status pada payment_event; tipe/batas dijaga definisi di bawah. |
| status_code | character varying(16) | Ya | — | Field status_code pada payment_event; tipe/batas dijaga definisi di bawah. |
| fraud_status | character varying(32) | Ya | — | Field fraud_status pada payment_event; tipe/batas dijaga definisi di bawah. |
| processed_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `payment_event_order_id_fkey`: `FOREIGN KEY (order_id) REFERENCES purchase_order(id)`
- `payment_event_pkey`: `PRIMARY KEY (id)`
- `payment_event_provider_provider_event_id_key`: `UNIQUE (provider, provider_event_id)`

### Index

- `payment_event_order_received_idx`: `CREATE INDEX payment_event_order_received_idx ON public.payment_event USING btree (order_id, received_at DESC)`
- `payment_event_pkey`: `CREATE UNIQUE INDEX payment_event_pkey ON public.payment_event USING btree (id)`
- `payment_event_provider_provider_event_id_key`: `CREATE UNIQUE INDEX payment_event_provider_provider_event_id_key ON public.payment_event USING btree (provider, provider_event_id)`

<a id="payment-presentation"></a>
## payment_presentation

**Aktif** — Instruksi bayar Core API per order: QR, nomor virtual account, atau tautan e-wallet.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| order_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| presentation_type | character varying(32) | Tidak | — | Field presentation_type pada payment_presentation; tipe/batas dijaga definisi di bawah. |
| bank | character varying(16) | Ya | — | Field bank pada payment_presentation; tipe/batas dijaga definisi di bawah. |
| account_number | character varying(64) | Ya | — | Field account_number pada payment_presentation; tipe/batas dijaga definisi di bawah. |
| biller_code | character varying(32) | Ya | — | Field biller_code pada payment_presentation; tipe/batas dijaga definisi di bawah. |
| bill_key | character varying(64) | Ya | — | Field bill_key pada payment_presentation; tipe/batas dijaga definisi di bawah. |
| qr_action_url | character varying(1000) | Ya | — | Field qr_action_url pada payment_presentation; tipe/batas dijaga definisi di bawah. |
| deeplink_url | character varying(1000) | Ya | — | Field deeplink_url pada payment_presentation; tipe/batas dijaga definisi di bawah. |
| fallback_url | character varying(1000) | Ya | — | Field fallback_url pada payment_presentation; tipe/batas dijaga definisi di bawah. |
| expires_at | timestamp with time zone | Tidak | — | Timestamp lifecycle sesuai konteks tabel. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| updated_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `payment_presentation_check`: `CHECK (((((presentation_type)::text = 'QR_CODE'::text) AND (qr_action_url IS NOT NULL) AND (bank IS NULL) AND (account_number IS NULL) AND (biller_code IS NULL) AND (bill_key IS NULL) AND (deeplink_url IS NULL) AND (fallback_url IS NULL)) OR (((presentation_type)::text = 'VIRTUAL_ACCOUNT'::text) AND (bank IS NOT NULL) AND (account_number IS NOT NULL) AND (biller_code IS NULL) AND (bill_key IS NULL) AND (qr_action_url IS NULL) AND (deeplink_url IS NULL) AND (fallback_url IS NULL)) OR (((presentation_type)::text = 'BILL_PAYMENT'::text) AND (biller_code IS NOT NULL) AND (bill_key IS NOT NULL) AND (bank IS NULL) AND (account_number IS NULL) AND (qr_action_url IS NULL) AND (deeplink_url IS NULL) AND (fallback_url IS NULL)) OR (((presentation_type)::text = 'E_WALLET'::text) AND ((deeplink_url IS NOT NULL) OR (fallback_url IS NOT NULL)) AND (bank IS NULL) AND (account_number IS NULL) AND (biller_code IS NULL) AND (bill_key IS NULL) AND (qr_action_url IS NULL))))`
- `payment_presentation_order_id_fkey`: `FOREIGN KEY (order_id) REFERENCES purchase_order(id) ON DELETE CASCADE`
- `payment_presentation_pkey`: `PRIMARY KEY (order_id)`
- `payment_presentation_presentation_type_check`: `CHECK (((presentation_type)::text = ANY ((ARRAY['QR_CODE'::character varying, 'VIRTUAL_ACCOUNT'::character varying, 'BILL_PAYMENT'::character varying, 'E_WALLET'::character varying])::text[])))`

### Index

- `payment_presentation_pkey`: `CREATE UNIQUE INDEX payment_presentation_pkey ON public.payment_presentation USING btree (order_id)`

<a id="plan"></a>
## plan

**Admin terversi** — Keluarga harga/manfaat immutable dan revisi penjualan.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| code | character varying(80) | Tidak | — | Field code pada plan; tipe/batas dijaga definisi di bawah. |
| name | character varying(120) | Tidak | — | Field name pada plan; tipe/batas dijaga definisi di bawah. |
| months | integer | Tidak | — | Field months pada plan; tipe/batas dijaga definisi di bawah. |
| amount_minor | bigint | Tidak | — | Nilai uang minor unit, bukan float. |
| currency | character(3) | Tidak | — | Field currency pada plan; tipe/batas dijaga definisi di bawah. |
| benefits | jsonb | Tidak | — | Field benefits pada plan; tipe/batas dijaga definisi di bawah. |
| active | boolean | Tidak | true | Field active pada plan; tipe/batas dijaga definisi di bawah. |
| family_code | character varying(80) | Tidak | — | Field family_code pada plan; tipe/batas dijaga definisi di bawah. |
| revision | integer | Tidak | 1 | Revision jawaban terakhir. |

### Constraint

- `plan_amount_minor_check`: `CHECK ((amount_minor >= 0))`
- `plan_code_key`: `UNIQUE (code)`
- `plan_family_revision_unique`: `UNIQUE (family_code, revision)`
- `plan_months_check`: `CHECK ((months > 0))`
- `plan_pkey`: `PRIMARY KEY (id)`
- `plan_revision_check`: `CHECK ((revision > 0))`

### Index

- `plan_code_key`: `CREATE UNIQUE INDEX plan_code_key ON public.plan USING btree (code)`
- `plan_family_revision_unique`: `CREATE UNIQUE INDEX plan_family_revision_unique ON public.plan USING btree (family_code, revision)`
- `plan_pkey`: `CREATE UNIQUE INDEX plan_pkey ON public.plan USING btree (id)`

### Trigger

- `plan_price_version_guard`: `CREATE TRIGGER plan_price_version_guard BEFORE DELETE OR UPDATE ON public.plan FOR EACH ROW EXECUTE FUNCTION protect_plan_price_version()`

<a id="points-balance"></a>
## points_balance

**Aktif** — Saldo poin terakhir per akun.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| user_id | uuid | Tidak | — | FK pemilik/pengguna. Lihat primary key. |
| balance | integer | Tidak | 0 | Field balance pada points_balance; tipe/batas dijaga definisi di bawah. |
| updated_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `points_balance_balance_check`: `CHECK ((balance >= 0))`
- `points_balance_pkey`: `PRIMARY KEY (user_id)`
- `points_balance_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE RESTRICT`

### Index

- `points_balance_pkey`: `CREATE UNIQUE INDEX points_balance_pkey ON public.points_balance USING btree (user_id)`

<a id="points-ledger"></a>
## points_ledger

**Aktif** — Riwayat setiap penambahan dan pengurangan poin.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| user_id | uuid | Tidak | — | FK pemilik/pengguna. |
| event_type | character varying(48) | Tidak | — | Field event_type pada points_ledger; tipe/batas dijaga definisi di bawah. |
| source_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| delta | integer | Tidak | — | Field delta pada points_ledger; tipe/batas dijaga definisi di bawah. |
| idempotency_key | character varying(160) | Tidak | — | Key client scoped per pengguna/order. |
| metadata | jsonb | Tidak | '{}'::jsonb | JSON metadata batch dasar; data scope baru tersedia pada kolom eksplisit. |
| occurred_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `points_ledger_delta_check`: `CHECK ((delta <> 0))`
- `points_ledger_pkey`: `PRIMARY KEY (id)`
- `points_ledger_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE RESTRICT`
- `points_ledger_user_id_idempotency_key_key`: `UNIQUE (user_id, idempotency_key)`

### Index

- `points_ledger_pkey`: `CREATE UNIQUE INDEX points_ledger_pkey ON public.points_ledger USING btree (id)`
- `points_ledger_user_id_idempotency_key_key`: `CREATE UNIQUE INDEX points_ledger_user_id_idempotency_key_key ON public.points_ledger USING btree (user_id, idempotency_key)`
- `points_ledger_user_occurred_idx`: `CREATE INDEX points_ledger_user_occurred_idx ON public.points_ledger USING btree (user_id, occurred_at DESC, id DESC)`

<a id="points-rule"></a>
## points_rule

**Aktif** — Jumlah poin per jenis kejadian.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| event_type | character varying(48) | Tidak | — | Field event_type pada points_rule; tipe/batas dijaga definisi di bawah. Lihat primary key. |
| points_delta | integer | Tidak | — | Field points_delta pada points_rule; tipe/batas dijaga definisi di bawah. |
| active | boolean | Tidak | true | Field active pada points_rule; tipe/batas dijaga definisi di bawah. |
| updated_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `points_rule_pkey`: `PRIMARY KEY (event_type)`
- `points_rule_points_delta_check`: `CHECK ((points_delta > 0))`

### Index

- `points_rule_pkey`: `CREATE UNIQUE INDEX points_rule_pkey ON public.points_rule USING btree (event_type)`

<a id="practice-exam-limit"></a>
## practice_exam_limit

**Aktif** — Batas soal per sesi latihan campuran untuk tiap jenis ujian, diatur admin.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| exam_type_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| max_question_count | integer | Tidak | — | Field max_question_count pada practice_exam_limit; tipe/batas dijaga definisi di bawah. |
| updated_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| updated_by | uuid | Ya | — | Field updated_by pada practice_exam_limit; tipe/batas dijaga definisi di bawah. |

### Constraint

- `practice_exam_limit_exam_type_id_fkey`: `FOREIGN KEY (exam_type_id) REFERENCES exam_type(id)`
- `practice_exam_limit_max_question_count_check`: `CHECK (((max_question_count >= 10) AND (max_question_count <= 50)))`
- `practice_exam_limit_pkey`: `PRIMARY KEY (exam_type_id)`
- `practice_exam_limit_updated_by_fkey`: `FOREIGN KEY (updated_by) REFERENCES app_user(id)`

### Index

- `practice_exam_limit_pkey`: `CREATE UNIQUE INDEX practice_exam_limit_pkey ON public.practice_exam_limit USING btree (exam_type_id)`

<a id="purchase-order"></a>
## purchase_order

**Aktif** — Order checkout: harga, voucher, dan status pembayaran.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| user_id | uuid | Tidak | — | FK pemilik/pengguna. |
| plan_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| provider_order_id | character varying(160) | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| amount_minor | bigint | Tidak | — | Nilai uang minor unit, bukan float. |
| currency | character(3) | Tidak | — | Field currency pada purchase_order; tipe/batas dijaga definisi di bawah. |
| status | character varying(24) | Tidak | 'PENDING'::character varying | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| idempotency_key | character varying(128) | Tidak | — | Key client scoped per pengguna/order. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| plan_code_snapshot | character varying(80) | Tidak | — | Field plan_code_snapshot pada purchase_order; tipe/batas dijaga definisi di bawah. |
| months_snapshot | integer | Tidak | — | Field months_snapshot pada purchase_order; tipe/batas dijaga definisi di bawah. |
| benefits_snapshot | jsonb | Tidak | — | Field benefits_snapshot pada purchase_order; tipe/batas dijaga definisi di bawah. |
| provider | character varying(48) | Ya | — | Field provider pada purchase_order; tipe/batas dijaga definisi di bawah. |
| expires_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| updated_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| checkout_token | character varying(255) | Ya | — | Field checkout_token pada purchase_order; tipe/batas dijaga definisi di bawah. |
| checkout_redirect_url | character varying(500) | Ya | — | Field checkout_redirect_url pada purchase_order; tipe/batas dijaga definisi di bawah. |
| provider_transaction_id | character varying(180) | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| provider_status | character varying(48) | Ya | — | Field provider_status pada purchase_order; tipe/batas dijaga definisi di bawah. |
| last_status_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| revision | bigint | Tidak | 0 | Revision jawaban terakhir. |
| request_hash | character(64) | Ya | — | SHA-256 mode/target/count untuk deteksi replay berbeda. |
| checkout_claim_until | timestamp with time zone | Ya | — | Field checkout_claim_until pada purchase_order; tipe/batas dijaga definisi di bawah. |
| reconcile_after | timestamp with time zone | Tidak | (now() + '00:01:00'::interval) | Field reconcile_after pada purchase_order; tipe/batas dijaga definisi di bawah. |
| selected_payment_method | character varying(32) | Ya | — | Field selected_payment_method pada purchase_order; tipe/batas dijaga definisi di bawah. |
| payment_flow | character varying(24) | Tidak | 'SNAP_REDIRECT'::character varying | Field payment_flow pada purchase_order; tipe/batas dijaga definisi di bawah. |
| presentation_type | character varying(32) | Ya | — | Field presentation_type pada purchase_order; tipe/batas dijaga definisi di bawah. |

### Constraint

- `purchase_order_amount_minor_check`: `CHECK ((amount_minor >= 0))`
- `purchase_order_months_snapshot_check`: `CHECK ((months_snapshot > 0))`
- `purchase_order_payment_flow_check`: `CHECK (((payment_flow)::text = ANY ((ARRAY['SNAP_REDIRECT'::character varying, 'CORE_API'::character varying])::text[])))`
- `purchase_order_pkey`: `PRIMARY KEY (id)`
- `purchase_order_plan_id_fkey`: `FOREIGN KEY (plan_id) REFERENCES plan(id)`
- `purchase_order_presentation_type_check`: `CHECK (((presentation_type IS NULL) OR ((presentation_type)::text = ANY ((ARRAY['QR_CODE'::character varying, 'VIRTUAL_ACCOUNT'::character varying, 'BILL_PAYMENT'::character varying, 'E_WALLET'::character varying])::text[]))))`
- `purchase_order_provider_order_id_key`: `UNIQUE (provider_order_id)`
- `purchase_order_selected_payment_method_check`: `CHECK (((selected_payment_method IS NULL) OR ((selected_payment_method)::text = ANY ((ARRAY['QRIS'::character varying, 'BCA_VA'::character varying, 'BNI_VA'::character varying, 'BRI_VA'::character varying, 'MANDIRI_BILL'::character varying, 'GOPAY'::character varying, 'SHOPEEPAY'::character varying, 'CREDIT_CARD'::character varying])::text[]))))`
- `purchase_order_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id)`
- `purchase_order_user_id_idempotency_key_key`: `UNIQUE (user_id, idempotency_key)`

### Index

- `purchase_order_midtrans_reconcile_idx`: `CREATE INDEX purchase_order_midtrans_reconcile_idx ON public.purchase_order USING btree (reconcile_after, id) WHERE (((provider)::text = 'MIDTRANS'::text) AND ((status)::text = 'PENDING'::text) AND ((provider_order_id)::text = (id)::text))`
- `purchase_order_pkey`: `CREATE UNIQUE INDEX purchase_order_pkey ON public.purchase_order USING btree (id)`
- `purchase_order_provider_order_id_key`: `CREATE UNIQUE INDEX purchase_order_provider_order_id_key ON public.purchase_order USING btree (provider_order_id)`
- `purchase_order_provider_transaction_idx`: `CREATE UNIQUE INDEX purchase_order_provider_transaction_idx ON public.purchase_order USING btree (provider, provider_transaction_id) WHERE (provider_transaction_id IS NOT NULL)`
- `purchase_order_status_created_idx`: `CREATE INDEX purchase_order_status_created_idx ON public.purchase_order USING btree (status, created_at DESC)`
- `purchase_order_user_created_idx`: `CREATE INDEX purchase_order_user_created_idx ON public.purchase_order USING btree (user_id, created_at DESC)`
- `purchase_order_user_id_idempotency_key_key`: `CREATE UNIQUE INDEX purchase_order_user_id_idempotency_key_key ON public.purchase_order USING btree (user_id, idempotency_key)`

<a id="question"></a>
## question

**Aktif** — Keluarga soal dan archive/provenance kandidat.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| subtest_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| code | character varying(80) | Tidak | — | Field code pada question; tipe/batas dijaga definisi di bawah. |
| archived_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| topic_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| candidate_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| usage_scope | character varying(16) | Tidak | 'BOTH'::character varying | Field usage_scope pada question; tipe/batas dijaga definisi di bawah. |
| withdrawn_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| publication_revision | bigint | Tidak | 0 | Field publication_revision pada question; tipe/batas dijaga definisi di bawah. |

### Constraint

- `question_candidate_id_fkey`: `FOREIGN KEY (candidate_id) REFERENCES import_candidate(id) ON DELETE SET NULL`
- `question_code_key`: `UNIQUE (code)`
- `question_id_subtest_unique`: `UNIQUE (id, subtest_id)`
- `question_pkey`: `PRIMARY KEY (id)`
- `question_subtest_id_fkey`: `FOREIGN KEY (subtest_id) REFERENCES subtest(id)`
- `question_topic_subtest_fk`: `FOREIGN KEY (topic_id, subtest_id) REFERENCES topic(id, subtest_id)`
- `question_usage_scope_check`: `CHECK (((usage_scope)::text = ANY ((ARRAY['PRACTICE'::character varying, 'TRYOUT'::character varying, 'BOTH'::character varying])::text[])))`

### Index

- `question_available_usage_idx`: `CREATE INDEX question_available_usage_idx ON public.question USING btree (usage_scope, subtest_id) WHERE ((archived_at IS NULL) AND (withdrawn_at IS NULL))`
- `question_candidate_unique_idx`: `CREATE UNIQUE INDEX question_candidate_unique_idx ON public.question USING btree (candidate_id) WHERE (candidate_id IS NOT NULL)`
- `question_code_key`: `CREATE UNIQUE INDEX question_code_key ON public.question USING btree (code)`
- `question_id_subtest_unique`: `CREATE UNIQUE INDEX question_id_subtest_unique ON public.question USING btree (id, subtest_id)`
- `question_pkey`: `CREATE UNIQUE INDEX question_pkey ON public.question USING btree (id)`
- `question_subtest_active_idx`: `CREATE INDEX question_subtest_active_idx ON public.question USING btree (subtest_id) WHERE (archived_at IS NULL)`
- `question_topic_active_idx`: `CREATE INDEX question_topic_active_idx ON public.question USING btree (topic_id) WHERE (archived_at IS NULL)`

### Trigger

- `question_usage_immutable`: `CREATE TRIGGER question_usage_immutable BEFORE UPDATE ON public.question FOR EACH ROW EXECUTE FUNCTION guard_immutable_usage()`

<a id="question-asset"></a>
## question_asset

**Read + schema** — Asset privat versi; belum upload/attach authoring API.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | gen_random_uuid() | UUID identitas record. Lihat primary key. |
| question_version_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| file_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| purpose | character varying(32) | Tidak | — | Jenis file/asset; IMPORT_SOURCE tidak boleh dibaca sebagai asset siswa. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| target | character varying(16) | Tidak | 'STEM'::character varying | Field target pada question_asset; tipe/batas dijaga definisi di bawah. |
| option_code | character varying(1) | Ya | — | Field option_code pada question_asset; tipe/batas dijaga definisi di bawah. |
| position | integer | Tidak | 0 | Field position pada question_asset; tipe/batas dijaga definisi di bawah. |

### Constraint

- `asset_option_target`: `CHECK (((((target)::text = 'OPTION'::text) AND ((option_code)::text = ANY ((ARRAY['A'::character varying, 'B'::character varying, 'C'::character varying, 'D'::character varying, 'E'::character varying])::text[]))) OR (((target)::text <> 'OPTION'::text) AND (option_code IS NULL))))`
- `question_asset_file_id_fkey`: `FOREIGN KEY (file_id) REFERENCES stored_file(id) ON DELETE RESTRICT`
- `question_asset_pkey`: `PRIMARY KEY (id)`
- `question_asset_position_check`: `CHECK (("position" >= 0))`
- `question_asset_question_version_id_file_id_purpose_key`: `UNIQUE (question_version_id, file_id, purpose)`
- `question_asset_question_version_id_fkey`: `FOREIGN KEY (question_version_id) REFERENCES question_version(id) ON DELETE RESTRICT`
- `question_asset_target_check`: `CHECK (((target)::text = ANY ((ARRAY['STEM'::character varying, 'OPTION'::character varying, 'EXPLANATION'::character varying])::text[])))`

### Index

- `question_asset_pkey`: `CREATE UNIQUE INDEX question_asset_pkey ON public.question_asset USING btree (id)`
- `question_asset_question_version_id_file_id_purpose_key`: `CREATE UNIQUE INDEX question_asset_question_version_id_file_id_purpose_key ON public.question_asset USING btree (question_version_id, file_id, purpose)`
- `question_asset_version_order_idx`: `CREATE INDEX question_asset_version_order_idx ON public.question_asset USING btree (question_version_id, target, option_code, "position", id)`

### Trigger

- `question_asset_source_guard`: `CREATE TRIGGER question_asset_source_guard BEFORE INSERT OR DELETE OR UPDATE ON public.question_asset FOR EACH ROW EXECUTE FUNCTION guard_question_asset_source()`

<a id="question-option"></a>
## question_option

**Aktif** — Opsi/kunci/bobot per versi.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| question_version_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| option_code | character varying(32) | Tidak | — | Field option_code pada question_option; tipe/batas dijaga definisi di bawah. |
| content | jsonb | Tidak | — | JSONB isi opsi, lazimnya {text:...}. |
| original_position | integer | Tidak | — | Field original_position pada question_option; tipe/batas dijaga definisi di bawah. |
| correct_key | boolean | Tidak | false | Kunci opsi; tidak dikirim pada sesi aktif. |
| score_weight | numeric(10,4) | Tidak | 0 | Bobot opsi untuk metode penilaian. |

### Constraint

- `question_option_pkey`: `PRIMARY KEY (id)`
- `question_option_question_version_id_fkey`: `FOREIGN KEY (question_version_id) REFERENCES question_version(id)`
- `question_option_question_version_id_option_code_key`: `UNIQUE (question_version_id, option_code)`
- `question_option_question_version_id_original_position_key`: `UNIQUE (question_version_id, original_position)`

### Index

- `question_option_pkey`: `CREATE UNIQUE INDEX question_option_pkey ON public.question_option USING btree (id)`
- `question_option_question_version_id_option_code_key`: `CREATE UNIQUE INDEX question_option_question_version_id_option_code_key ON public.question_option USING btree (question_version_id, option_code)`
- `question_option_question_version_id_original_position_key`: `CREATE UNIQUE INDEX question_option_question_version_id_original_position_key ON public.question_option USING btree (question_version_id, original_position)`
- `question_option_version_idx`: `CREATE INDEX question_option_version_idx ON public.question_option USING btree (question_version_id)`

### Trigger

- `question_option_immutable_guard`: `CREATE TRIGGER question_option_immutable_guard BEFORE INSERT OR DELETE OR UPDATE ON public.question_option FOR EACH ROW EXECUTE FUNCTION prevent_published_question_option_changes()`

<a id="question-publishing-metric"></a>
## question_publishing_metric

**Aktif** — Hitungan kejadian dalam alur publikasi soal.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | gen_random_uuid() | UUID identitas record. Lihat primary key. |
| metric_name | character varying(80) | Tidak | — | Field metric_name pada question_publishing_metric; tipe/batas dijaga definisi di bawah. |
| dimensions | jsonb | Tidak | '{}'::jsonb | Field dimensions pada question_publishing_metric; tipe/batas dijaga definisi di bawah. |
| quantity | bigint | Tidak | 1 | Field quantity pada question_publishing_metric; tipe/batas dijaga definisi di bawah. |
| occurred_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `question_publishing_metric_pkey`: `PRIMARY KEY (id)`
- `question_publishing_metric_quantity_check`: `CHECK ((quantity > 0))`

### Index

- `question_publishing_metric_name_time_idx`: `CREATE INDEX question_publishing_metric_name_time_idx ON public.question_publishing_metric USING btree (metric_name, occurred_at DESC)`
- `question_publishing_metric_pkey`: `CREATE UNIQUE INDEX question_publishing_metric_pkey ON public.question_publishing_metric USING btree (id)`

<a id="question-set"></a>
## question_set

**Aktif** — Identitas sumber jenis ujian/tahun immutable, status ACTIVE atau ARCHIVED.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | gen_random_uuid() | UUID identitas record. Lihat primary key. |
| exam_type_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| code | character varying(80) | Tidak | — | Field code pada question_set; tipe/batas dijaga definisi di bawah. |
| source_year | integer | Tidak | — | Field source_year pada question_set; tipe/batas dijaga definisi di bawah. |
| title | character varying(180) | Tidak | — | Field title pada question_set; tipe/batas dijaga definisi di bawah. |
| status | character varying(24) | Tidak | 'ACTIVE'::character varying | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| created_by | uuid | Ya | — | Field created_by pada question_set; tipe/batas dijaga definisi di bawah. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| usage_scope | character varying(16) | Tidak | 'BOTH'::character varying | Field usage_scope pada question_set; tipe/batas dijaga definisi di bawah. |
| revision | bigint | Tidak | 0 | Revision jawaban terakhir. |
| student_published_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| student_published_by | uuid | Ya | — | Field student_published_by pada question_set; tipe/batas dijaga definisi di bawah. |

### Constraint

- `question_set_code_key`: `UNIQUE (code)`
- `question_set_created_by_fkey`: `FOREIGN KEY (created_by) REFERENCES app_user(id)`
- `question_set_exam_type_id_fkey`: `FOREIGN KEY (exam_type_id) REFERENCES exam_type(id)`
- `question_set_id_exam_type_id_key`: `UNIQUE (id, exam_type_id)`
- `question_set_id_source_year_key`: `UNIQUE (id, source_year)`
- `question_set_pkey`: `PRIMARY KEY (id)`
- `question_set_publication_requires_active`: `CHECK (((student_published_at IS NULL) OR ((status)::text = 'ACTIVE'::text)))`
- `question_set_revision_check`: `CHECK ((revision >= 0))`
- `question_set_source_year_check`: `CHECK (((source_year >= 1900) AND (source_year <= 2200)))`
- `question_set_status_check`: `CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'ARCHIVED'::character varying])::text[])))`
- `question_set_student_published_by_fkey`: `FOREIGN KEY (student_published_by) REFERENCES app_user(id)`
- `question_set_usage_scope_check`: `CHECK (((usage_scope)::text = ANY ((ARRAY['PRACTICE'::character varying, 'TRYOUT'::character varying, 'BOTH'::character varying])::text[])))`

### Index

- `question_set_code_key`: `CREATE UNIQUE INDEX question_set_code_key ON public.question_set USING btree (code)`
- `question_set_id_exam_type_id_key`: `CREATE UNIQUE INDEX question_set_id_exam_type_id_key ON public.question_set USING btree (id, exam_type_id)`
- `question_set_id_source_year_key`: `CREATE UNIQUE INDEX question_set_id_source_year_key ON public.question_set USING btree (id, source_year)`
- `question_set_pkey`: `CREATE UNIQUE INDEX question_set_pkey ON public.question_set USING btree (id)`
- `question_set_type_year_idx`: `CREATE INDEX question_set_type_year_idx ON public.question_set USING btree (exam_type_id, source_year)`

### Trigger

- `question_set_revision_guard`: `CREATE TRIGGER question_set_revision_guard BEFORE UPDATE ON public.question_set FOR EACH ROW EXECUTE FUNCTION bump_question_set_revision()`
- `source_identity_guard`: `CREATE TRIGGER source_identity_guard BEFORE UPDATE ON public.question_set FOR EACH ROW EXECUTE FUNCTION guard_source_identity()`
- `source_usage_immutable`: `CREATE TRIGGER source_usage_immutable BEFORE UPDATE ON public.question_set FOR EACH ROW EXECUTE FUNCTION guard_immutable_usage()`

<a id="question-set-item"></a>
## question_set_item

**Aktif** — Keanggotaan N:M master soal, kode sumber per subtes dan composite FK lingkup.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| question_set_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| question_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| exam_type_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| subtest_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| source_item_code | character varying(80) | Tidak | — | Field source_item_code pada question_set_item; tipe/batas dijaga definisi di bawah. |

### Constraint

- `question_set_item_pkey`: `PRIMARY KEY (question_set_id, question_id)`
- `question_set_item_question_id_subtest_id_fkey`: `FOREIGN KEY (question_id, subtest_id) REFERENCES question(id, subtest_id)`
- `question_set_item_question_set_id_exam_type_id_fkey`: `FOREIGN KEY (question_set_id, exam_type_id) REFERENCES question_set(id, exam_type_id)`
- `question_set_item_question_set_id_subtest_id_source_item_co_key`: `UNIQUE (question_set_id, subtest_id, source_item_code)`
- `question_set_item_subtest_id_exam_type_id_fkey`: `FOREIGN KEY (subtest_id, exam_type_id) REFERENCES subtest(id, exam_type_id)`

### Index

- `question_set_item_pkey`: `CREATE UNIQUE INDEX question_set_item_pkey ON public.question_set_item USING btree (question_set_id, question_id)`
- `question_set_item_question_idx`: `CREATE INDEX question_set_item_question_idx ON public.question_set_item USING btree (question_id, question_set_id)`
- `question_set_item_question_set_id_subtest_id_source_item_co_key`: `CREATE UNIQUE INDEX question_set_item_question_set_id_subtest_id_source_item_co_key ON public.question_set_item USING btree (question_set_id, subtest_id, source_item_code)`

### Trigger

- `question_source_usage_guard`: `CREATE TRIGGER question_source_usage_guard BEFORE INSERT OR UPDATE ON public.question_set_item FOR EACH ROW EXECUTE FUNCTION guard_question_usage()`

<a id="question-set-practice-section"></a>
## question_set_practice_section

**Aktif** — Jumlah soal terbanyak per sesi latihan untuk tiap subtes, diatur admin saat publish.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| question_set_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| subtest_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| question_count | integer | Tidak | — | Field question_count pada question_set_practice_section; tipe/batas dijaga definisi di bawah. |

### Constraint

- `question_set_practice_section_pkey`: `PRIMARY KEY (question_set_id, subtest_id)`
- `question_set_practice_section_question_count_check`: `CHECK (((question_count >= 1) AND (question_count <= 50)))`
- `question_set_practice_section_question_set_id_fkey`: `FOREIGN KEY (question_set_id) REFERENCES question_set(id) ON DELETE CASCADE`
- `question_set_practice_section_subtest_id_fkey`: `FOREIGN KEY (subtest_id) REFERENCES subtest(id)`

### Index

- `question_set_practice_section_pkey`: `CREATE UNIQUE INDEX question_set_practice_section_pkey ON public.question_set_practice_section USING btree (question_set_id, subtest_id)`

<a id="question-set-release"></a>
## question_set_release

**Aktif** — Rilis sumber soal beserta keputusan admin.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| question_set_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| release_number | integer | Tidak | — | Field release_number pada question_set_release; tipe/batas dijaga definisi di bawah. |
| status | character varying(24) | Tidak | — | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| usage_scope | character varying(16) | Tidak | — | Field usage_scope pada question_set_release; tipe/batas dijaga definisi di bawah. |
| selection | jsonb | Tidak | '{}'::jsonb | Field selection pada question_set_release; tipe/batas dijaga definisi di bawah. |
| requested_count | integer | Tidak | — | Field requested_count pada question_set_release; tipe/batas dijaga definisi di bawah. |
| excluded_count | integer | Tidak | — | Field excluded_count pada question_set_release; tipe/batas dijaga definisi di bawah. |
| revision | bigint | Tidak | 0 | Revision jawaban terakhir. |
| created_by | uuid | Ya | — | Field created_by pada question_set_release; tipe/batas dijaga definisi di bawah. |
| submitted_by | uuid | Ya | — | Field submitted_by pada question_set_release; tipe/batas dijaga definisi di bawah. |
| approved_by | uuid | Ya | — | Field approved_by pada question_set_release; tipe/batas dijaga definisi di bawah. |
| rejected_by | uuid | Ya | — | Field rejected_by pada question_set_release; tipe/batas dijaga definisi di bawah. |
| superseded_by | uuid | Ya | — | Field superseded_by pada question_set_release; tipe/batas dijaga definisi di bawah. |
| submitted_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| approved_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| rejected_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| decision_reason | character varying(500) | Ya | — | Field decision_reason pada question_set_release; tipe/batas dijaga definisi di bawah. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| updated_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `question_set_release_approved_by_fkey`: `FOREIGN KEY (approved_by) REFERENCES app_user(id)`
- `question_set_release_created_by_fkey`: `FOREIGN KEY (created_by) REFERENCES app_user(id)`
- `question_set_release_excluded_count_check`: `CHECK ((excluded_count >= 0))`
- `question_set_release_id_question_set_id_key`: `UNIQUE (id, question_set_id)`
- `question_set_release_pkey`: `PRIMARY KEY (id)`
- `question_set_release_question_set_id_fkey`: `FOREIGN KEY (question_set_id) REFERENCES question_set(id)`
- `question_set_release_question_set_id_release_number_key`: `UNIQUE (question_set_id, release_number)`
- `question_set_release_rejected_by_fkey`: `FOREIGN KEY (rejected_by) REFERENCES app_user(id)`
- `question_set_release_release_number_check`: `CHECK ((release_number > 0))`
- `question_set_release_requested_count_check`: `CHECK ((requested_count >= 0))`
- `question_set_release_revision_check`: `CHECK ((revision >= 0))`
- `question_set_release_status_check`: `CHECK (((status)::text = ANY ((ARRAY['DRAFT'::character varying, 'SUBMITTED'::character varying, 'APPROVED'::character varying, 'REJECTED'::character varying, 'SUPERSEDED'::character varying])::text[])))`
- `question_set_release_submitted_by_fkey`: `FOREIGN KEY (submitted_by) REFERENCES app_user(id)`
- `question_set_release_superseded_by_fkey`: `FOREIGN KEY (superseded_by) REFERENCES question_set_release(id)`
- `question_set_release_usage_scope_check`: `CHECK (((usage_scope)::text = ANY ((ARRAY['PRACTICE'::character varying, 'TRYOUT'::character varying, 'BOTH'::character varying])::text[])))`

### Index

- `question_set_release_id_question_set_id_key`: `CREATE UNIQUE INDEX question_set_release_id_question_set_id_key ON public.question_set_release USING btree (id, question_set_id)`
- `question_set_release_one_approved_idx`: `CREATE UNIQUE INDEX question_set_release_one_approved_idx ON public.question_set_release USING btree (question_set_id, usage_scope) WHERE ((status)::text = 'APPROVED'::text)`
- `question_set_release_pkey`: `CREATE UNIQUE INDEX question_set_release_pkey ON public.question_set_release USING btree (id)`
- `question_set_release_question_set_id_release_number_key`: `CREATE UNIQUE INDEX question_set_release_question_set_id_release_number_key ON public.question_set_release USING btree (question_set_id, release_number)`
- `question_set_release_review_queue_idx`: `CREATE INDEX question_set_release_review_queue_idx ON public.question_set_release USING btree (status, submitted_at, id)`

### Trigger

- `question_set_release_scope_guard`: `CREATE TRIGGER question_set_release_scope_guard BEFORE INSERT OR UPDATE OF question_set_id, usage_scope ON public.question_set_release FOR EACH ROW EXECUTE FUNCTION guard_question_set_release_scope()`
- `question_set_release_transition_guard`: `CREATE TRIGGER question_set_release_transition_guard BEFORE UPDATE ON public.question_set_release FOR EACH ROW EXECUTE FUNCTION guard_question_set_release_transition()`

<a id="question-set-release-item"></a>
## question_set_release_item

**Aktif** — Versi soal yang dibekukan dalam rilis.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| release_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| question_set_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| position | integer | Tidak | — | Field position pada question_set_release_item; tipe/batas dijaga definisi di bawah. Lihat primary key. |
| question_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| question_version_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| subtest_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| topic_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| source_item_code | character varying(80) | Tidak | — | Field source_item_code pada question_set_release_item; tipe/batas dijaga definisi di bawah. |
| difficulty | character varying(24) | Ya | — | Field difficulty pada question_set_release_item; tipe/batas dijaga definisi di bawah. |
| answer_type | character varying(32) | Tidak | — | Field answer_type pada question_set_release_item; tipe/batas dijaga definisi di bawah. |

### Constraint

- `question_set_release_item_pkey`: `PRIMARY KEY (release_id, "position")`
- `question_set_release_item_position_check`: `CHECK (("position" > 0))`
- `question_set_release_item_question_id_subtest_id_fkey`: `FOREIGN KEY (question_id, subtest_id) REFERENCES question(id, subtest_id)`
- `question_set_release_item_question_set_id_question_id_fkey`: `FOREIGN KEY (question_set_id, question_id) REFERENCES question_set_item(question_set_id, question_id)`
- `question_set_release_item_question_version_id_question_id_fkey`: `FOREIGN KEY (question_version_id, question_id) REFERENCES question_version(id, question_id)`
- `question_set_release_item_release_id_question_id_key`: `UNIQUE (release_id, question_id)`
- `question_set_release_item_release_id_question_set_id_fkey`: `FOREIGN KEY (release_id, question_set_id) REFERENCES question_set_release(id, question_set_id) ON DELETE CASCADE`
- `question_set_release_item_topic_id_fkey`: `FOREIGN KEY (topic_id) REFERENCES topic(id)`

### Index

- `question_set_release_item_pkey`: `CREATE UNIQUE INDEX question_set_release_item_pkey ON public.question_set_release_item USING btree (release_id, "position")`
- `question_set_release_item_release_id_question_id_key`: `CREATE UNIQUE INDEX question_set_release_item_release_id_question_id_key ON public.question_set_release_item USING btree (release_id, question_id)`
- `question_set_release_item_source_idx`: `CREATE INDEX question_set_release_item_source_idx ON public.question_set_release_item USING btree (question_set_id, subtest_id, difficulty)`
- `question_set_release_item_version_idx`: `CREATE INDEX question_set_release_item_version_idx ON public.question_set_release_item USING btree (question_version_id, release_id)`

### Trigger

- `question_set_release_item_guard`: `CREATE TRIGGER question_set_release_item_guard BEFORE INSERT OR DELETE OR UPDATE ON public.question_set_release_item FOR EACH ROW EXECUTE FUNCTION guard_question_set_release_item()`

<a id="question-version"></a>
## question_version

**Aktif** — Konten/sumber/status versi; editor_revision untuk edit draft.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| question_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| version | integer | Tidak | — | Field version pada question_version; tipe/batas dijaga definisi di bawah. |
| stem | jsonb | Tidak | — | JSONB konten versi, lazimnya {text:...}. |
| explanation | text | Ya | — | Field explanation pada question_version; tipe/batas dijaga definisi di bawah. |
| source_year | integer | Ya | — | Field source_year pada question_version; tipe/batas dijaga definisi di bawah. |
| difficulty | character varying(24) | Ya | — | Field difficulty pada question_version; tipe/batas dijaga definisi di bawah. |
| status | character varying(24) | Tidak | — | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| shuffle_allowed | boolean | Tidak | true | Field shuffle_allowed pada question_version; tipe/batas dijaga definisi di bawah. |
| created_by | uuid | Ya | — | Field created_by pada question_version; tipe/batas dijaga definisi di bawah. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| source_title | character varying(180) | Ya | — | Field source_title pada question_version; tipe/batas dijaga definisi di bawah. |
| source_page | integer | Ya | — | Field source_page pada question_version; tipe/batas dijaga definisi di bawah. |
| editor_revision | bigint | Tidak | 0 | Field editor_revision pada question_version; tipe/batas dijaga definisi di bawah. |
| answer_type | character varying(24) | Tidak | 'SINGLE_CHOICE'::character varying | Field answer_type pada question_version; tipe/batas dijaga definisi di bawah. |
| answer_key | jsonb | Tidak | '{}'::jsonb | Field answer_key pada question_version; tipe/batas dijaga definisi di bawah. |

### Constraint

- `question_version_answer_key_check`: `CHECK ((jsonb_typeof(answer_key) = 'object'::text))`
- `question_version_answer_type_check`: `CHECK (((answer_type)::text = ANY ((ARRAY['SINGLE_CHOICE'::character varying, 'MULTIPLE_CHOICE'::character varying, 'MULTIPLE_CHOICE_EXACT'::character varying, 'TRUE_FALSE_MATRIX'::character varying, 'NUMERIC_SHORT_ANSWER'::character varying])::text[])))`
- `question_version_created_by_fkey`: `FOREIGN KEY (created_by) REFERENCES app_user(id)`
- `question_version_editor_revision_check`: `CHECK ((editor_revision >= 0))`
- `question_version_id_question_unique`: `UNIQUE (id, question_id)`
- `question_version_pkey`: `PRIMARY KEY (id)`
- `question_version_question_id_fkey`: `FOREIGN KEY (question_id) REFERENCES question(id)`
- `question_version_question_id_id_unique`: `UNIQUE (question_id, id)`
- `question_version_question_id_version_key`: `UNIQUE (question_id, version)`
- `question_version_source_page_check`: `CHECK ((source_page > 0))`
- `question_version_version_check`: `CHECK ((version > 0))`

### Index

- `question_latest_published_idx`: `CREATE INDEX question_latest_published_idx ON public.question_version USING btree (question_id, version DESC) WHERE ((status)::text = 'PUBLISHED'::text)`
- `question_version_id_question_unique`: `CREATE UNIQUE INDEX question_version_id_question_unique ON public.question_version USING btree (id, question_id)`
- `question_version_pkey`: `CREATE UNIQUE INDEX question_version_pkey ON public.question_version USING btree (id)`
- `question_version_question_id_id_unique`: `CREATE UNIQUE INDEX question_version_question_id_id_unique ON public.question_version USING btree (question_id, id)`
- `question_version_question_id_version_key`: `CREATE UNIQUE INDEX question_version_question_id_version_key ON public.question_version USING btree (question_id, version)`
- `question_version_status_idx`: `CREATE INDEX question_version_status_idx ON public.question_version USING btree (status)`

### Trigger

- `question_version_immutable_guard`: `CREATE TRIGGER question_version_immutable_guard BEFORE DELETE OR UPDATE ON public.question_version FOR EACH ROW EXECUTE FUNCTION prevent_published_question_version_changes()`

<a id="quota-configuration"></a>
## quota_configuration

**Aktif** — Batas tryout harian per tingkat keanggotaan.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| membership_tier | character varying(24) | Tidak | — | Field membership_tier pada quota_configuration; tipe/batas dijaga definisi di bawah. Lihat primary key. |
| daily_tryout_limit | integer | Tidak | — | Field daily_tryout_limit pada quota_configuration; tipe/batas dijaga definisi di bawah. |
| updated_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `quota_configuration_daily_tryout_limit_check`: `CHECK ((daily_tryout_limit > 0))`
- `quota_configuration_membership_tier_check`: `CHECK (((membership_tier)::text = ANY ((ARRAY['FREE'::character varying, 'PREMIUM'::character varying])::text[])))`
- `quota_configuration_pkey`: `PRIMARY KEY (membership_tier)`

### Index

- `quota_configuration_pkey`: `CREATE UNIQUE INDEX quota_configuration_pkey ON public.quota_configuration USING btree (membership_tier)`

<a id="quota-day"></a>
## quota_day

**Aktif** — Jumlah tryout yang dimulai per akun dan tanggal WIB.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| user_id | uuid | Tidak | — | FK pemilik/pengguna. Lihat primary key. |
| day_wib | date | Tidak | — | Tanggal Asia/Jakarta. Lihat primary key. |
| used_count | smallint | Tidak | 0 | Counter harian, CHECK 0..2. |

### Constraint

- `quota_day_pkey`: `PRIMARY KEY (user_id, day_wib)`
- `quota_day_used_count_check`: `CHECK (((used_count >= 0) AND (used_count <= 1000)))`
- `quota_day_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id)`

### Index

- `quota_day_pkey`: `CREATE UNIQUE INDEX quota_day_pkey ON public.quota_day USING btree (user_id, day_wib)`

<a id="quota-grant"></a>
## quota_grant

**Aktif** — Tambahan kuota hasil penukaran beserta sisa dan masa berlakunya.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| user_id | uuid | Tidak | — | FK pemilik/pengguna. |
| mode | character varying(24) | Tidak | — | Field mode pada quota_grant; tipe/batas dijaga definisi di bawah. |
| granted_count | integer | Tidak | — | Field granted_count pada quota_grant; tipe/batas dijaga definisi di bawah. |
| used_count | integer | Tidak | 0 | Counter harian, CHECK 0..2. |
| source_ledger_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| expires_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `quota_grant_check`: `CHECK (((used_count >= 0) AND (used_count <= granted_count)))`
- `quota_grant_granted_count_check`: `CHECK ((granted_count > 0))`
- `quota_grant_mode_check`: `CHECK (((mode)::text = ANY ((ARRAY['TRYOUT'::character varying, 'PRACTICE'::character varying])::text[])))`
- `quota_grant_pkey`: `PRIMARY KEY (id)`
- `quota_grant_source_ledger_id_fkey`: `FOREIGN KEY (source_ledger_id) REFERENCES points_ledger(id) ON DELETE RESTRICT`
- `quota_grant_source_ledger_id_key`: `UNIQUE (source_ledger_id)`
- `quota_grant_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE RESTRICT`

### Index

- `quota_grant_available_idx`: `CREATE INDEX quota_grant_available_idx ON public.quota_grant USING btree (user_id, mode, expires_at) WHERE (used_count < granted_count)`
- `quota_grant_pkey`: `CREATE UNIQUE INDEX quota_grant_pkey ON public.quota_grant USING btree (id)`
- `quota_grant_source_ledger_id_key`: `CREATE UNIQUE INDEX quota_grant_source_ledger_id_key ON public.quota_grant USING btree (source_ledger_id)`

<a id="quota-product"></a>
## quota_product

**Aktif** — Tambahan kuota yang bisa ditukar dengan poin.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| code | character varying(48) | Tidak | — | Field code pada quota_product; tipe/batas dijaga definisi di bawah. Lihat primary key. |
| mode | character varying(24) | Tidak | — | Field mode pada quota_product; tipe/batas dijaga definisi di bawah. |
| quota_amount | integer | Tidak | — | Field quota_amount pada quota_product; tipe/batas dijaga definisi di bawah. |
| points_cost | integer | Tidak | — | Field points_cost pada quota_product; tipe/batas dijaga definisi di bawah. |
| validity_days | integer | Ya | — | Field validity_days pada quota_product; tipe/batas dijaga definisi di bawah. |
| active | boolean | Tidak | true | Field active pada quota_product; tipe/batas dijaga definisi di bawah. |

### Constraint

- `quota_product_mode_check`: `CHECK (((mode)::text = ANY ((ARRAY['TRYOUT'::character varying, 'PRACTICE'::character varying])::text[])))`
- `quota_product_pkey`: `PRIMARY KEY (code)`
- `quota_product_points_cost_check`: `CHECK ((points_cost > 0))`
- `quota_product_quota_amount_check`: `CHECK ((quota_amount > 0))`
- `quota_product_validity_days_check`: `CHECK (((validity_days IS NULL) OR (validity_days > 0)))`

### Index

- `quota_product_pkey`: `CREATE UNIQUE INDEX quota_product_pkey ON public.quota_product USING btree (code)`

<a id="quota-usage"></a>
## quota_usage

**Aktif** — Satu pemakaian kuota per attempt.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| attempt_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| user_id | uuid | Tidak | — | FK pemilik/pengguna. |
| day_wib | date | Tidak | — | Tanggal Asia/Jakarta. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `quota_usage_attempt_id_fkey`: `FOREIGN KEY (attempt_id) REFERENCES attempt(id)`
- `quota_usage_attempt_owner_fk`: `FOREIGN KEY (attempt_id, user_id) REFERENCES attempt(id, user_id) ON DELETE RESTRICT`
- `quota_usage_pkey`: `PRIMARY KEY (attempt_id)`
- `quota_usage_user_id_day_wib_fkey`: `FOREIGN KEY (user_id, day_wib) REFERENCES quota_day(user_id, day_wib)`

### Index

- `quota_usage_pkey`: `CREATE UNIQUE INDEX quota_usage_pkey ON public.quota_usage USING btree (attempt_id)`
- `quota_usage_user_day_idx`: `CREATE INDEX quota_usage_user_day_idx ON public.quota_usage USING btree (user_id, day_wib)`

<a id="refund-request"></a>
## refund_request

**Kasus operasional** — Permintaan idempoten PENDING_PROVIDER; tidak memindahkan uang.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| order_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| requested_by | uuid | Tidak | — | Field requested_by pada refund_request; tipe/batas dijaga definisi di bawah. |
| amount_minor | bigint | Tidak | — | Nilai uang minor unit, bukan float. |
| currency | character(3) | Tidak | — | Field currency pada refund_request; tipe/batas dijaga definisi di bawah. |
| status | character varying(24) | Tidak | 'PENDING_PROVIDER'::character varying | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| reason | character varying(500) | Tidak | — | Field reason pada refund_request; tipe/batas dijaga definisi di bawah. |
| idempotency_key | character varying(128) | Tidak | — | Key client scoped per pengguna/order. |
| request_id | character varying(100) | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| completed_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `refund_request_amount_minor_check`: `CHECK ((amount_minor > 0))`
- `refund_request_order_id_fkey`: `FOREIGN KEY (order_id) REFERENCES purchase_order(id)`
- `refund_request_order_id_idempotency_key_key`: `UNIQUE (order_id, idempotency_key)`
- `refund_request_pkey`: `PRIMARY KEY (id)`
- `refund_request_requested_by_fkey`: `FOREIGN KEY (requested_by) REFERENCES app_user(id)`
- `refund_request_status_check`: `CHECK (((status)::text = ANY ((ARRAY['PENDING_PROVIDER'::character varying, 'PROCESSING'::character varying, 'SUCCEEDED'::character varying, 'FAILED'::character varying, 'CANCELLED'::character varying])::text[])))`

### Index

- `refund_order_status_idx`: `CREATE INDEX refund_order_status_idx ON public.refund_request USING btree (order_id, status)`
- `refund_request_order_id_idempotency_key_key`: `CREATE UNIQUE INDEX refund_request_order_id_idempotency_key_key ON public.refund_request USING btree (order_id, idempotency_key)`
- `refund_request_pkey`: `CREATE UNIQUE INDEX refund_request_pkey ON public.refund_request USING btree (id)`

<a id="request-rate-limit"></a>
## request_rate_limit

**Aktif** — Hitungan permintaan per jendela waktu; data lama dihapus worker.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| scope | character varying(64) | Tidak | — | Field scope pada request_rate_limit; tipe/batas dijaga definisi di bawah. Lihat primary key. |
| subject_hash | character(64) | Tidak | — | Field subject_hash pada request_rate_limit; tipe/batas dijaga definisi di bawah. Lihat primary key. |
| window_start | timestamp with time zone | Tidak | — | Field window_start pada request_rate_limit; tipe/batas dijaga definisi di bawah. Lihat primary key. |
| hit_count | integer | Tidak | — | Field hit_count pada request_rate_limit; tipe/batas dijaga definisi di bawah. |
| expires_at | timestamp with time zone | Tidak | — | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `request_rate_limit_hit_count_check`: `CHECK ((hit_count > 0))`
- `request_rate_limit_pkey`: `PRIMARY KEY (scope, subject_hash, window_start)`

### Index

- `request_rate_limit_expiry_idx`: `CREATE INDEX request_rate_limit_expiry_idx ON public.request_rate_limit USING btree (expires_at)`
- `request_rate_limit_pkey`: `CREATE UNIQUE INDEX request_rate_limit_pkey ON public.request_rate_limit USING btree (scope, subject_hash, window_start)`

<a id="score-run"></a>
## score_run

**Aktif** — Hasil, policyVersion, correctionVersion dan input hash.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| attempt_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| policy_version | character varying(80) | Tidak | — | Field policy_version pada score_run; tipe/batas dijaga definisi di bawah. |
| correction_version | integer | Tidak | 1 | Field correction_version pada score_run; tipe/batas dijaga definisi di bawah. |
| input_hash | character varying(128) | Tidak | — | Hash input scoring yang tersimpan. |
| total_score | numeric(12,4) | Tidak | — | Field total_score pada score_run; tipe/batas dijaga definisi di bawah. |
| details | jsonb | Tidak | — | JSON hasil scoring. |
| computed_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| scoring_policy_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |

### Constraint

- `score_run_attempt_id_fkey`: `FOREIGN KEY (attempt_id) REFERENCES attempt(id)`
- `score_run_attempt_id_policy_version_correction_version_inpu_key`: `UNIQUE (attempt_id, policy_version, correction_version, input_hash)`
- `score_run_pkey`: `PRIMARY KEY (id)`
- `score_run_scoring_policy_fk`: `FOREIGN KEY (scoring_policy_id) REFERENCES scoring_policy(id) ON DELETE RESTRICT`

### Index

- `score_run_attempt_id_policy_version_correction_version_inpu_key`: `CREATE UNIQUE INDEX score_run_attempt_id_policy_version_correction_version_inpu_key ON public.score_run USING btree (attempt_id, policy_version, correction_version, input_hash)`
- `score_run_attempt_time_idx`: `CREATE INDEX score_run_attempt_time_idx ON public.score_run USING btree (attempt_id, computed_at DESC)`
- `score_run_pkey`: `CREATE UNIQUE INDEX score_run_pkey ON public.score_run USING btree (id)`

<a id="score-section"></a>
## score_section

**Aktif** — Rincian hasil per subtes.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| score_run_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| subtest_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| correct_count | integer | Tidak | — | Field correct_count pada score_section; tipe/batas dijaga definisi di bawah. |
| wrong_count | integer | Tidak | — | Field wrong_count pada score_section; tipe/batas dijaga definisi di bawah. |
| empty_count | integer | Tidak | — | Field empty_count pada score_section; tipe/batas dijaga definisi di bawah. |
| points | numeric(12,4) | Tidak | — | Field points pada score_section; tipe/batas dijaga definisi di bawah. |
| max_points | numeric(12,4) | Tidak | — | Field max_points pada score_section; tipe/batas dijaga definisi di bawah. |
| accuracy | numeric(7,4) | Tidak | — | Field accuracy pada score_section; tipe/batas dijaga definisi di bawah. |

### Constraint

- `score_section_accuracy_check`: `CHECK (((accuracy >= (0)::numeric) AND (accuracy <= (100)::numeric)))`
- `score_section_correct_count_check`: `CHECK ((correct_count >= 0))`
- `score_section_empty_count_check`: `CHECK ((empty_count >= 0))`
- `score_section_max_points_check`: `CHECK ((max_points >= (0)::numeric))`
- `score_section_pkey`: `PRIMARY KEY (score_run_id, subtest_id)`
- `score_section_score_run_id_fkey`: `FOREIGN KEY (score_run_id) REFERENCES score_run(id) ON DELETE RESTRICT`
- `score_section_subtest_id_fkey`: `FOREIGN KEY (subtest_id) REFERENCES subtest(id) ON DELETE RESTRICT`
- `score_section_wrong_count_check`: `CHECK ((wrong_count >= 0))`

### Index

- `score_section_pkey`: `CREATE UNIQUE INDEX score_section_pkey ON public.score_section USING btree (score_run_id, subtest_id)`

<a id="scoring-policy"></a>
## scoring_policy

**Aktif** — Konfigurasi scoring terversi.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | gen_random_uuid() | UUID identitas record. Lihat primary key. |
| code | character varying(100) | Tidak | — | Field code pada scoring_policy; tipe/batas dijaga definisi di bawah. |
| version | integer | Tidak | — | Field version pada scoring_policy; tipe/batas dijaga definisi di bawah. |
| method | character varying(48) | Tidak | — | Field method pada scoring_policy; tipe/batas dijaga definisi di bawah. |
| rules | jsonb | Tidak | — | JSON konfigurasi policy terversi. |
| aggregation | character varying(48) | Tidak | — | Field aggregation pada scoring_policy; tipe/batas dijaga definisi di bawah. |
| scale | numeric(12,4) | Tidak | — | Field scale pada scoring_policy; tipe/batas dijaga definisi di bawah. |
| rounding | character varying(32) | Tidak | — | Field rounding pada scoring_policy; tipe/batas dijaga definisi di bawah. |
| code_hash | character varying(128) | Tidak | — | Field code_hash pada scoring_policy; tipe/batas dijaga definisi di bawah. |
| status | character varying(24) | Tidak | 'DRAFT'::character varying | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `scoring_policy_code_version_key`: `UNIQUE (code, version)`
- `scoring_policy_pkey`: `PRIMARY KEY (id)`
- `scoring_policy_version_check`: `CHECK ((version > 0))`

### Index

- `scoring_policy_code_version_key`: `CREATE UNIQUE INDEX scoring_policy_code_version_key ON public.scoring_policy USING btree (code, version)`
- `scoring_policy_pkey`: `CREATE UNIQUE INDEX scoring_policy_pkey ON public.scoring_policy USING btree (id)`

### Trigger

- `scoring_policy_immutable_guard`: `CREATE TRIGGER scoring_policy_immutable_guard BEFORE DELETE OR UPDATE ON public.scoring_policy FOR EACH ROW EXECUTE FUNCTION prevent_referenced_scoring_policy_changes()`

<a id="staff-bulk-publish-item"></a>
## staff_bulk_publish_item

**Aktif** — Soal yang diterbitkan dalam satu publikasi massal.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| request_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| position | integer | Tidak | — | Field position pada staff_bulk_publish_item; tipe/batas dijaga definisi di bawah. Lihat primary key. |
| question_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| published_version_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |

### Constraint

- `staff_bulk_publish_item_pkey`: `PRIMARY KEY (request_id, "position")`
- `staff_bulk_publish_item_position_check`: `CHECK (("position" >= 0))`
- `staff_bulk_publish_item_published_version_id_fkey`: `FOREIGN KEY (published_version_id) REFERENCES question_version(id)`
- `staff_bulk_publish_item_question_id_fkey`: `FOREIGN KEY (question_id) REFERENCES question(id)`
- `staff_bulk_publish_item_request_id_fkey`: `FOREIGN KEY (request_id) REFERENCES staff_bulk_publish_request(id) ON DELETE CASCADE`
- `staff_bulk_publish_item_request_id_question_id_key`: `UNIQUE (request_id, question_id)`

### Index

- `staff_bulk_publish_item_pkey`: `CREATE UNIQUE INDEX staff_bulk_publish_item_pkey ON public.staff_bulk_publish_item USING btree (request_id, "position")`
- `staff_bulk_publish_item_request_id_question_id_key`: `CREATE UNIQUE INDEX staff_bulk_publish_item_request_id_question_id_key ON public.staff_bulk_publish_item USING btree (request_id, question_id)`

<a id="staff-bulk-publish-request"></a>
## staff_bulk_publish_request

**Aktif** — Permintaan publikasi massal agar pengulangan tidak diproses dua kali.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| actor_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| idempotency_key | character varying(128) | Tidak | — | Key client scoped per pengguna/order. |
| request_hash | character varying(64) | Tidak | — | SHA-256 mode/target/count untuk deteksi replay berbeda. |
| reason | character varying(500) | Tidak | — | Field reason pada staff_bulk_publish_request; tipe/batas dijaga definisi di bawah. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `staff_bulk_publish_request_actor_id_fkey`: `FOREIGN KEY (actor_id) REFERENCES app_user(id)`
- `staff_bulk_publish_request_actor_id_idempotency_key_key`: `UNIQUE (actor_id, idempotency_key)`
- `staff_bulk_publish_request_pkey`: `PRIMARY KEY (id)`

### Index

- `staff_bulk_publish_request_actor_id_idempotency_key_key`: `CREATE UNIQUE INDEX staff_bulk_publish_request_actor_id_idempotency_key_key ON public.staff_bulk_publish_request USING btree (actor_id, idempotency_key)`
- `staff_bulk_publish_request_pkey`: `CREATE UNIQUE INDEX staff_bulk_publish_request_pkey ON public.staff_bulk_publish_request USING btree (id)`

<a id="stored-file"></a>
## stored_file

**Aktif** — Metadata file; binary tetap disk privat.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| relative_path | character varying(500) | Tidak | — | Lokasi relatif dalam storage privat, bukan URL publik. |
| sha256 | character(64) | Tidak | — | Checksum isi file, 64 karakter hex. |
| size_bytes | bigint | Tidak | — | Field size_bytes pada stored_file; tipe/batas dijaga definisi di bawah. |
| mime_type | character varying(160) | Tidak | — | Field mime_type pada stored_file; tipe/batas dijaga definisi di bawah. |
| uploaded_by | uuid | Tidak | — | Field uploaded_by pada stored_file; tipe/batas dijaga definisi di bawah. |
| visibility | character varying(24) | Tidak | 'PRIVATE'::character varying | Field visibility pada stored_file; tipe/batas dijaga definisi di bawah. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| original_name | character varying(180) | Ya | — | Field original_name pada stored_file; tipe/batas dijaga definisi di bawah. |
| purpose | character varying(24) | Tidak | 'QUESTION_ASSET'::character varying | Jenis file/asset; IMPORT_SOURCE tidak boleh dibaca sebagai asset siswa. |
| storage_provider | character varying(16) | Tidak | 'LOCAL'::character varying | Field storage_provider pada stored_file; tipe/batas dijaga definisi di bawah. |

### Constraint

- `stored_file_pkey`: `PRIMARY KEY (id)`
- `stored_file_purpose_check`: `CHECK (((purpose)::text = ANY ((ARRAY['QUESTION_ASSET'::character varying, 'IMPORT_SOURCE'::character varying])::text[])))`
- `stored_file_relative_path_key`: `UNIQUE (relative_path)`
- `stored_file_size_bytes_check`: `CHECK ((size_bytes >= 0))`
- `stored_file_storage_provider_check`: `CHECK (((storage_provider)::text = ANY ((ARRAY['LOCAL'::character varying, 'S3'::character varying])::text[])))`
- `stored_file_uploaded_by_fkey`: `FOREIGN KEY (uploaded_by) REFERENCES app_user(id)`

### Index

- `import_batch_checksum_scope_idx`: `CREATE INDEX import_batch_checksum_scope_idx ON public.stored_file USING btree (uploaded_by, sha256) WHERE ((purpose)::text = 'IMPORT_SOURCE'::text)`
- `stored_file_pkey`: `CREATE UNIQUE INDEX stored_file_pkey ON public.stored_file USING btree (id)`
- `stored_file_relative_path_key`: `CREATE UNIQUE INDEX stored_file_relative_path_key ON public.stored_file USING btree (relative_path)`
- `stored_file_sha256_idx`: `CREATE INDEX stored_file_sha256_idx ON public.stored_file USING btree (sha256)`

<a id="subscription"></a>
## subscription

**Aktif** — Masa langganan dari pembayaran yang diterima, serta pencabutan oleh admin.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | gen_random_uuid() | UUID identitas record. Lihat primary key. |
| user_id | uuid | Tidak | — | FK pemilik/pengguna. |
| starts_at | timestamp with time zone | Tidak | — | Timestamp lifecycle sesuai konteks tabel. |
| ends_at | timestamp with time zone | Tidak | — | Timestamp lifecycle sesuai konteks tabel. |
| status | character varying(24) | Tidak | — | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `subscription_check`: `CHECK ((ends_at > starts_at))`
- `subscription_pkey`: `PRIMARY KEY (id)`
- `subscription_user_id_ends_at_key`: `UNIQUE (user_id, ends_at)`
- `subscription_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE RESTRICT`

### Index

- `subscription_pkey`: `CREATE UNIQUE INDEX subscription_pkey ON public.subscription USING btree (id)`
- `subscription_user_ends_idx`: `CREATE INDEX subscription_user_ends_idx ON public.subscription USING btree (user_id, ends_at DESC)`
- `subscription_user_id_ends_at_key`: `CREATE UNIQUE INDEX subscription_user_id_ends_at_key ON public.subscription USING btree (user_id, ends_at)`

<a id="subtest"></a>
## subtest

**Aktif/admin** — Subtes dalam jenis ujian; parent immutable.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| exam_type_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| code | character varying(40) | Tidak | — | Field code pada subtest; tipe/batas dijaga definisi di bawah. |
| name | character varying(120) | Tidak | — | Field name pada subtest; tipe/batas dijaga definisi di bawah. |
| active | boolean | Tidak | true | Field active pada subtest; tipe/batas dijaga definisi di bawah. |

### Constraint

- `subtest_exam_type_id_code_key`: `UNIQUE (exam_type_id, code)`
- `subtest_exam_type_id_fkey`: `FOREIGN KEY (exam_type_id) REFERENCES exam_type(id)`
- `subtest_id_exam_type_unique`: `UNIQUE (id, exam_type_id)`
- `subtest_pkey`: `PRIMARY KEY (id)`

### Index

- `subtest_exam_type_id_code_key`: `CREATE UNIQUE INDEX subtest_exam_type_id_code_key ON public.subtest USING btree (exam_type_id, code)`
- `subtest_id_exam_type_unique`: `CREATE UNIQUE INDEX subtest_id_exam_type_unique ON public.subtest USING btree (id, exam_type_id)`
- `subtest_pkey`: `CREATE UNIQUE INDEX subtest_pkey ON public.subtest USING btree (id)`

<a id="target"></a>
## target

**Aktif** — Tujuan institusi/program; belum master institusi resmi.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | gen_random_uuid() | UUID identitas record. Lihat primary key. |
| kind | character varying(32) | Tidak | — | Field kind pada target; tipe/batas dijaga definisi di bawah. |
| institution | character varying(180) | Ya | — | Field institution pada target; tipe/batas dijaga definisi di bawah. |
| program | character varying(180) | Ya | — | Field program pada target; tipe/batas dijaga definisi di bawah. |
| source_status | character varying(32) | Tidak | 'USER_SELECTED'::character varying | Field source_status pada target; tipe/batas dijaga definisi di bawah. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `target_kind_check`: `CHECK (((kind)::text = ANY ((ARRAY['CAMPUS'::character varying, 'CIVIL_SERVICE'::character varying, 'ACADEMY'::character varying, 'SCHOOL'::character varying, 'OTHER'::character varying])::text[])))`
- `target_pkey`: `PRIMARY KEY (id)`

### Index

- `target_kind_institution_idx`: `CREATE INDEX target_kind_institution_idx ON public.target USING btree (kind, institution)`
- `target_pkey`: `CREATE UNIQUE INDEX target_pkey ON public.target USING btree (id)`

<a id="topic"></a>
## topic

**Aktif/admin** — Topik dalam subtes; parent immutable.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | gen_random_uuid() | UUID identitas record. Lihat primary key. |
| subtest_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| name | character varying(160) | Tidak | — | Field name pada topic; tipe/batas dijaga definisi di bawah. |
| active | boolean | Tidak | true | Field active pada topic; tipe/batas dijaga definisi di bawah. |
| code | character varying(80) | Tidak | — | Field code pada topic; tipe/batas dijaga definisi di bawah. |

### Constraint

- `topic_code_format_check`: `CHECK (((code)::text ~ '^[A-Z][A-Z0-9_]{1,79}$'::text))`
- `topic_id_subtest_id_key`: `UNIQUE (id, subtest_id)`
- `topic_pkey`: `PRIMARY KEY (id)`
- `topic_subtest_code_key`: `UNIQUE (subtest_id, code)`
- `topic_subtest_id_fkey`: `FOREIGN KEY (subtest_id) REFERENCES subtest(id)`
- `topic_subtest_id_name_key`: `UNIQUE (subtest_id, name)`

### Index

- `topic_id_subtest_id_key`: `CREATE UNIQUE INDEX topic_id_subtest_id_key ON public.topic USING btree (id, subtest_id)`
- `topic_pkey`: `CREATE UNIQUE INDEX topic_pkey ON public.topic USING btree (id)`
- `topic_subtest_code_key`: `CREATE UNIQUE INDEX topic_subtest_code_key ON public.topic USING btree (subtest_id, code)`
- `topic_subtest_id_name_key`: `CREATE UNIQUE INDEX topic_subtest_id_name_key ON public.topic USING btree (subtest_id, name)`

### Trigger

- `topic_code_default`: `CREATE TRIGGER topic_code_default BEFORE INSERT OR UPDATE OF code ON public.topic FOR EACH ROW EXECUTE FUNCTION assign_topic_code()`

<a id="trial-result"></a>
## trial_result

**Aktif** — Skor coba 5 soal yang dikirim browser; satu per akun dan hanya untuk ditampilkan.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| user_id | uuid | Tidak | — | FK pemilik/pengguna. Lihat primary key. |
| category | character varying(16) | Tidak | — | Field category pada trial_result; tipe/batas dijaga definisi di bawah. |
| completed_at | timestamp with time zone | Tidak | — | Timestamp lifecycle sesuai konteks tabel. |
| items | jsonb | Tidak | — | Field items pada trial_result; tipe/batas dijaga definisi di bawah. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `trial_result_category_check`: `CHECK (((category)::text = ANY ((ARRAY['UTBK'::character varying, 'CPNS'::character varying, 'KEDINASAN'::character varying, 'SEKOLAH'::character varying])::text[])))`
- `trial_result_items_check`: `CHECK (((jsonb_typeof(items) = 'array'::text) AND (jsonb_array_length(items) = 5)))`
- `trial_result_pkey`: `PRIMARY KEY (user_id)`
- `trial_result_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE CASCADE`

### Index

- `trial_result_pkey`: `CREATE UNIQUE INDEX trial_result_pkey ON public.trial_result USING btree (user_id)`

<a id="tryout-integrity-event"></a>
## tryout_integrity_event

**Aktif** — Pelanggaran keluar tab atau layar penuh pada sesi tryout.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| event_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| attempt_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| user_id | uuid | Tidak | — | FK pemilik/pengguna. |
| idempotency_key | character varying(128) | Tidak | — | Key client scoped per pengguna/order. |
| event_type | character varying(24) | Tidak | — | Field event_type pada tryout_integrity_event; tipe/batas dijaga definisi di bawah. |
| occurred_at | timestamp with time zone | Tidak | — | Timestamp lifecycle sesuai konteks tabel. |
| received_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| violation_count | integer | Tidak | — | Field violation_count pada tryout_integrity_event; tipe/batas dijaga definisi di bawah. |
| auto_finalized | boolean | Tidak | false | Field auto_finalized pada tryout_integrity_event; tipe/batas dijaga definisi di bawah. |

### Constraint

- `tryout_integrity_event_attempt_id_fkey`: `FOREIGN KEY (attempt_id) REFERENCES attempt(id)`
- `tryout_integrity_event_attempt_id_idempotency_key_key`: `UNIQUE (attempt_id, idempotency_key)`
- `tryout_integrity_event_attempt_id_violation_count_key`: `UNIQUE (attempt_id, violation_count)`
- `tryout_integrity_event_event_type_check`: `CHECK (((event_type)::text = ANY ((ARRAY['TAB_HIDDEN'::character varying, 'FULLSCREEN_EXIT'::character varying])::text[])))`
- `tryout_integrity_event_pkey`: `PRIMARY KEY (event_id)`
- `tryout_integrity_event_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id)`
- `tryout_integrity_event_violation_count_check`: `CHECK ((violation_count > 0))`

### Index

- `tryout_integrity_event_attempt_id_idempotency_key_key`: `CREATE UNIQUE INDEX tryout_integrity_event_attempt_id_idempotency_key_key ON public.tryout_integrity_event USING btree (attempt_id, idempotency_key)`
- `tryout_integrity_event_attempt_id_violation_count_key`: `CREATE UNIQUE INDEX tryout_integrity_event_attempt_id_violation_count_key ON public.tryout_integrity_event USING btree (attempt_id, violation_count)`
- `tryout_integrity_event_attempt_received_idx`: `CREATE INDEX tryout_integrity_event_attempt_received_idx ON public.tryout_integrity_event USING btree (attempt_id, received_at DESC)`
- `tryout_integrity_event_pkey`: `CREATE UNIQUE INDEX tryout_integrity_event_pkey ON public.tryout_integrity_event USING btree (event_id)`

<a id="user-profile"></a>
## user_profile

**Aktif** — Profil siswa, sekolah/kelas, target dan consent/opt-in.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| user_id | uuid | Tidak | — | FK pemilik/pengguna. Lihat primary key. |
| display_name | character varying(120) | Tidak | — | Field display_name pada user_profile; tipe/batas dijaga definisi di bawah. |
| target_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| leaderboard_opt_in | boolean | Tidak | false | Field leaderboard_opt_in pada user_profile; tipe/batas dijaga definisi di bawah. |
| consent | jsonb | Tidak | '{}'::jsonb | Field consent pada user_profile; tipe/batas dijaga definisi di bawah. |
| updated_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| school_name | character varying(180) | Ya | — | Field school_name pada user_profile; tipe/batas dijaga definisi di bawah. |
| school_grade | character varying(32) | Ya | — | Field school_grade pada user_profile; tipe/batas dijaga definisi di bawah. |
| target_score | integer | Ya | — | Field target_score pada user_profile; tipe/batas dijaga definisi di bawah. |

### Constraint

- `user_profile_pkey`: `PRIMARY KEY (user_id)`
- `user_profile_target_id_fkey`: `FOREIGN KEY (target_id) REFERENCES target(id) ON DELETE SET NULL`
- `user_profile_target_score_check`: `CHECK (((target_score IS NULL) OR ((target_score >= 0) AND (target_score <= 1000))))`
- `user_profile_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE CASCADE`

### Index

- `user_profile_pkey`: `CREATE UNIQUE INDEX user_profile_pkey ON public.user_profile USING btree (user_id)`

<a id="user-role"></a>
## user_role

**Aktif** — Role many-to-many berbasis kode; tidak menciptakan superuser otomatis.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| user_id | uuid | Tidak | — | FK pemilik/pengguna. Lihat primary key. |
| role_code | character varying(32) | Tidak | — | CUSTOMER / QUESTION_STAFF / PLATFORM_ADMIN. Lihat primary key. |

### Constraint

- `user_role_code_check`: `CHECK (((role_code)::text = ANY ((ARRAY['CUSTOMER'::character varying, 'QUESTION_STAFF'::character varying, 'PLATFORM_ADMIN'::character varying])::text[])))`
- `user_role_pkey`: `PRIMARY KEY (user_id, role_code)`
- `user_role_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id)`

### Index

- `user_role_pkey`: `CREATE UNIQUE INDEX user_role_pkey ON public.user_role USING btree (user_id, role_code)`

### Trigger

- `role_session_revision`: `CREATE TRIGGER role_session_revision AFTER INSERT OR DELETE OR UPDATE ON public.user_role FOR EACH ROW EXECUTE FUNCTION invalidate_role_sessions()`

<a id="visitor-event"></a>
## visitor_event

**Aktif** — Kejadian pengunjung untuk analitik; ID pengunjung disimpan sebagai hash.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| client_event_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| visitor_hash | character(64) | Tidak | — | Field visitor_hash pada visitor_event; tipe/batas dijaga definisi di bawah. |
| user_id | uuid | Ya | — | FK pemilik/pengguna. |
| order_id | uuid | Ya | — | Referensi identitas; lihat foreign key di bawah. |
| source | character varying(80) | Tidak | — | Field source pada visitor_event; tipe/batas dijaga definisi di bawah. |
| event_type | character varying(32) | Tidak | — | Field event_type pada visitor_event; tipe/batas dijaga definisi di bawah. |
| path | character varying(500) | Ya | — | Field path pada visitor_event; tipe/batas dijaga definisi di bawah. |
| occurred_at | timestamp with time zone | Tidak | — | Timestamp lifecycle sesuai konteks tabel. |
| received_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `visitor_event_client_event_id_key`: `UNIQUE (client_event_id)`
- `visitor_event_event_type_check`: `CHECK (((event_type)::text = ANY ((ARRAY['ACCESS'::character varying, 'REGISTRATION'::character varying, 'CHECKOUT'::character varying, 'EXAM_SESSION'::character varying])::text[])))`
- `visitor_event_order_id_fkey`: `FOREIGN KEY (order_id) REFERENCES purchase_order(id)`
- `visitor_event_pkey`: `PRIMARY KEY (id)`
- `visitor_event_user_id_fkey`: `FOREIGN KEY (user_id) REFERENCES app_user(id)`

### Index

- `visitor_event_client_event_id_key`: `CREATE UNIQUE INDEX visitor_event_client_event_id_key ON public.visitor_event USING btree (client_event_id)`
- `visitor_event_occurred_idx`: `CREATE INDEX visitor_event_occurred_idx ON public.visitor_event USING btree (occurred_at DESC, id DESC)`
- `visitor_event_order_idx`: `CREATE INDEX visitor_event_order_idx ON public.visitor_event USING btree (order_id) WHERE (order_id IS NOT NULL)`
- `visitor_event_pkey`: `CREATE UNIQUE INDEX visitor_event_pkey ON public.visitor_event USING btree (id)`
- `visitor_event_source_occurred_idx`: `CREATE INDEX visitor_event_source_occurred_idx ON public.visitor_event USING btree (source, occurred_at DESC)`
- `visitor_event_type_occurred_idx`: `CREATE INDEX visitor_event_type_occurred_idx ON public.visitor_event USING btree (event_type, occurred_at DESC)`
- `visitor_event_visitor_occurred_idx`: `CREATE INDEX visitor_event_visitor_occurred_idx ON public.visitor_event USING btree (visitor_hash, occurred_at DESC)`

<a id="voucher"></a>
## voucher

**Aktif** — Voucher potongan nominal, masa berlaku, dan batas pemakaian.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| code | character varying(40) | Tidak | — | Field code pada voucher; tipe/batas dijaga definisi di bawah. |
| plan_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| discount_minor | bigint | Tidak | — | Field discount_minor pada voucher; tipe/batas dijaga definisi di bawah. |
| starts_at | timestamp with time zone | Tidak | — | Timestamp lifecycle sesuai konteks tabel. |
| ends_at | timestamp with time zone | Tidak | — | Timestamp lifecycle sesuai konteks tabel. |
| total_quota | integer | Tidak | — | Field total_quota pada voucher; tipe/batas dijaga definisi di bawah. |
| per_account_limit | integer | Tidak | — | Field per_account_limit pada voucher; tipe/batas dijaga definisi di bawah. |
| active | boolean | Tidak | — | Field active pada voucher; tipe/batas dijaga definisi di bawah. |
| archived_at | timestamp with time zone | Ya | — | Timestamp lifecycle sesuai konteks tabel. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| updated_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| show_to_students | boolean | Tidak | false | Field show_to_students pada voucher; tipe/batas dijaga definisi di bawah. |
| show_banner | boolean | Tidak | true | Field show_banner pada voucher; tipe/batas dijaga definisi di bawah. |
| show_popup | boolean | Tidak | true | Field show_popup pada voucher; tipe/batas dijaga definisi di bawah. |
| repeat_after_days | integer | Ya | 3 | Field repeat_after_days pada voucher; tipe/batas dijaga definisi di bawah. |

### Constraint

- `voucher_check`: `CHECK ((ends_at > starts_at))`
- `voucher_check1`: `CHECK (((per_account_limit >= 1) AND (per_account_limit <= total_quota)))`
- `voucher_check2`: `CHECK (((archived_at IS NULL) OR (NOT active)))`
- `voucher_code_check`: `CHECK (((code)::text ~ '^[A-Z0-9][A-Z0-9_-]{1,39}$'::text))`
- `voucher_code_key`: `UNIQUE (code)`
- `voucher_discount_minor_check`: `CHECK ((discount_minor > 0))`
- `voucher_display_place_check`: `CHECK (((NOT show_to_students) OR show_banner OR show_popup))`
- `voucher_pkey`: `PRIMARY KEY (id)`
- `voucher_plan_id_fkey`: `FOREIGN KEY (plan_id) REFERENCES plan(id)`
- `voucher_repeat_after_days_check`: `CHECK (((repeat_after_days >= 1) AND (repeat_after_days <= 365)))`
- `voucher_total_quota_check`: `CHECK ((total_quota > 0))`

### Index

- `voucher_code_key`: `CREATE UNIQUE INDEX voucher_code_key ON public.voucher USING btree (code)`
- `voucher_pkey`: `CREATE UNIQUE INDEX voucher_pkey ON public.voucher USING btree (id)`

<a id="voucher-redemption"></a>
## voucher_redemption

**Aktif** — Pemakaian voucher per order: RESERVED, USED, atau RELEASED.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| order_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| voucher_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| code_snapshot | character varying(40) | Tidak | — | Field code_snapshot pada voucher_redemption; tipe/batas dijaga definisi di bawah. |
| original_amount_minor | bigint | Tidak | — | Field original_amount_minor pada voucher_redemption; tipe/batas dijaga definisi di bawah. |
| discount_minor | bigint | Tidak | — | Field discount_minor pada voucher_redemption; tipe/batas dijaga definisi di bawah. |
| status | character varying(12) | Tidak | — | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| updated_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |

### Constraint

- `voucher_redemption_check`: `CHECK (((discount_minor > 0) AND (discount_minor < original_amount_minor)))`
- `voucher_redemption_order_id_fkey`: `FOREIGN KEY (order_id) REFERENCES purchase_order(id)`
- `voucher_redemption_pkey`: `PRIMARY KEY (order_id)`
- `voucher_redemption_status_check`: `CHECK (((status)::text = ANY ((ARRAY['RESERVED'::character varying, 'USED'::character varying, 'RELEASED'::character varying])::text[])))`
- `voucher_redemption_voucher_id_fkey`: `FOREIGN KEY (voucher_id) REFERENCES voucher(id)`

### Index

- `voucher_redemption_pkey`: `CREATE UNIQUE INDEX voucher_redemption_pkey ON public.voucher_redemption USING btree (order_id)`
- `voucher_redemption_quota_idx`: `CREATE INDEX voucher_redemption_quota_idx ON public.voucher_redemption USING btree (voucher_id, status, order_id) WHERE ((status)::text = ANY ((ARRAY['RESERVED'::character varying, 'USED'::character varying])::text[]))`

<a id="workbook-template"></a>
## workbook_template

**Aktif** — Identitas template resmi per jenis ujian.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| exam_type_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| code | character varying(80) | Tidak | — | Field code pada workbook_template; tipe/batas dijaga definisi di bawah. |

### Constraint

- `workbook_template_exam_type_id_code_key`: `UNIQUE (exam_type_id, code)`
- `workbook_template_exam_type_id_fkey`: `FOREIGN KEY (exam_type_id) REFERENCES exam_type(id)`
- `workbook_template_pkey`: `PRIMARY KEY (id)`

### Index

- `workbook_template_exam_type_id_code_key`: `CREATE UNIQUE INDEX workbook_template_exam_type_id_code_key ON public.workbook_template USING btree (exam_type_id, code)`
- `workbook_template_pkey`: `CREATE UNIQUE INDEX workbook_template_pkey ON public.workbook_template USING btree (id)`

### Trigger

- `template_identity_guard`: `CREATE TRIGGER template_identity_guard BEFORE UPDATE ON public.workbook_template FOR EACH ROW EXECUTE FUNCTION guard_template_identity()`

<a id="workbook-template-sheet"></a>
## workbook_template_sheet

**Aktif** — Pemetaan tetap nama/urutan sheet ke subtes dengan guard lingkup jenis ujian.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| version_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. Lihat primary key. |
| position | integer | Tidak | — | Field position pada workbook_template_sheet; tipe/batas dijaga definisi di bawah. Lihat primary key. |
| sheet_name | character varying(31) | Tidak | — | Field sheet_name pada workbook_template_sheet; tipe/batas dijaga definisi di bawah. |
| subtest_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |

### Constraint

- `workbook_template_sheet_pkey`: `PRIMARY KEY (version_id, "position")`
- `workbook_template_sheet_position_check`: `CHECK (("position" >= 0))`
- `workbook_template_sheet_subtest_id_fkey`: `FOREIGN KEY (subtest_id) REFERENCES subtest(id)`
- `workbook_template_sheet_version_id_fkey`: `FOREIGN KEY (version_id) REFERENCES workbook_template_version(id)`
- `workbook_template_sheet_version_id_sheet_name_key`: `UNIQUE (version_id, sheet_name)`
- `workbook_template_sheet_version_id_subtest_id_key`: `UNIQUE (version_id, subtest_id)`

### Index

- `workbook_template_sheet_pkey`: `CREATE UNIQUE INDEX workbook_template_sheet_pkey ON public.workbook_template_sheet USING btree (version_id, "position")`
- `workbook_template_sheet_version_id_sheet_name_key`: `CREATE UNIQUE INDEX workbook_template_sheet_version_id_sheet_name_key ON public.workbook_template_sheet USING btree (version_id, sheet_name)`
- `workbook_template_sheet_version_id_subtest_id_key`: `CREATE UNIQUE INDEX workbook_template_sheet_version_id_subtest_id_key ON public.workbook_template_sheet USING btree (version_id, subtest_id)`

### Trigger

- `template_sheet_immutable`: `CREATE TRIGGER template_sheet_immutable BEFORE INSERT OR DELETE OR UPDATE ON public.workbook_template_sheet FOR EACH ROW EXECUTE FUNCTION guard_template_definition()`
- `template_sheet_scope`: `CREATE TRIGGER template_sheet_scope BEFORE INSERT OR UPDATE ON public.workbook_template_sheet FOR EACH ROW EXECUTE FUNCTION validate_template_scope()`

<a id="workbook-template-version"></a>
## workbook_template_version

**Aktif** — Versi header dan urutan template, immutable setelah PUBLISHED.

| Kolom | Tipe PostgreSQL | NULL | Default | Makna/catatan |
|---|---|---|---|---|
| id | uuid | Tidak | — | UUID identitas record. Lihat primary key. |
| template_id | uuid | Tidak | — | Referensi identitas; lihat foreign key di bawah. |
| version | integer | Tidak | — | Field version pada workbook_template_version; tipe/batas dijaga definisi di bawah. |
| status | character varying(16) | Tidak | 'DRAFT'::character varying | Status resource; service hanya memakai subset yang dijelaskan pada arsitektur. |
| headers | jsonb | Tidak | — | Field headers pada workbook_template_version; tipe/batas dijaga definisi di bawah. |
| created_at | timestamp with time zone | Tidak | now() | Timestamp lifecycle sesuai konteks tabel. |
| schema_version | integer | Tidak | 1 | Field schema_version pada workbook_template_version; tipe/batas dijaga definisi di bawah. |
| metadata | jsonb | Tidak | '{}'::jsonb | JSON metadata batch dasar; data scope baru tersedia pada kolom eksplisit. |

### Constraint

- `workbook_template_version_headers_check`: `CHECK ((jsonb_typeof(headers) = 'array'::text))`
- `workbook_template_version_metadata_check`: `CHECK ((jsonb_typeof(metadata) = 'object'::text))`
- `workbook_template_version_pkey`: `PRIMARY KEY (id)`
- `workbook_template_version_schema_version_check`: `CHECK ((schema_version = ANY (ARRAY[1, 2, 3])))`
- `workbook_template_version_status_check`: `CHECK (((status)::text = ANY ((ARRAY['DRAFT'::character varying, 'PUBLISHED'::character varying])::text[])))`
- `workbook_template_version_template_id_fkey`: `FOREIGN KEY (template_id) REFERENCES workbook_template(id)`
- `workbook_template_version_template_id_version_key`: `UNIQUE (template_id, version)`
- `workbook_template_version_version_check`: `CHECK ((version > 0))`

### Index

- `workbook_template_version_pkey`: `CREATE UNIQUE INDEX workbook_template_version_pkey ON public.workbook_template_version USING btree (id)`
- `workbook_template_version_template_id_version_key`: `CREATE UNIQUE INDEX workbook_template_version_template_id_version_key ON public.workbook_template_version USING btree (template_id, version)`

### Trigger

- `template_publish_guard`: `CREATE TRIGGER template_publish_guard BEFORE UPDATE OF status ON public.workbook_template_version FOR EACH ROW EXECUTE FUNCTION validate_template_publish()`
- `template_version_immutable`: `CREATE TRIGGER template_version_immutable BEFORE DELETE OR UPDATE ON public.workbook_template_version FOR EACH ROW EXECUTE FUNCTION guard_template_definition()`
