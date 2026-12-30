# Kamus DTO dan key JSON

[Indeks](README.md) · [API](03-api-reference.md)

Tipe dan batas berasal dari schema runtime yang disesuaikan dengan DTO/behavior. Kolom **Wajib input** berlaku saat model digunakan sebagai request; bukan janji semua response field non-null. Tanda null dijelaskan pada tipe/catatan.

Bean Validation @NotBlank juga melarang string kosong/whitespace meskipun hasil OpenAPI dapat menulis minLength=0. Constraint model request tidak otomatis menjadi validasi hasil ekstraksi PDF; kandidat bisa belum lengkap.

Primitive boolean/numeric request dikirim eksplisit. FinalizeRequest.abandon dan AnswerRequest.flagged adalah Boolean opsional; nilainya mempunyai default sebagaimana API reference.

<a id="accessgrant"></a>
## AccessGrant

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| startsAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| endsAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "startsAt": "2026-12-28T07:00:00Z",
  "endsAt": "2027-01-28T07:00:00Z"
}
```

<a id="actionitem"></a>
## ActionItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| itemType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| resourceId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| title | string | Tidak ditandai | — | Judul paket/blueprint. |
| actionCode | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| createdAt | string (date-time) | Tidak ditandai | — | Timestamp pembuatan record. |
| updatedAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "itemType": "IMPORT",
  "resourceId": "00000000-0000-4000-8000-000000000101",
  "title": "Sumber UTBK 2025 paket A",
  "actionCode": "CANDIDATE_UNSAVED",
  "status": "READY",
  "createdAt": "2026-11-22T01:00:00Z",
  "updatedAt": "2026-11-22T01:00:00Z"
}
```

<a id="activerequest"></a>
## ActiveRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| active | boolean | Ya | — | Hak/grant masih berlaku saat server membaca. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "active": false,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

<a id="activesubscription"></a>
## ActiveSubscription

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| planCode | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| planName | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| startsAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| endsAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "status": "ACTIVE",
  "planCode": "PREMIUM_MONTH_R1",
  "planName": "Premium 1 bulan",
  "startsAt": "2026-12-01T00:00:00Z",
  "endsAt": "2027-01-01T00:00:00Z"
}
```

<a id="admindecision"></a>
## AdminDecision

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "reason": "Pemeriksaan operasional berdasarkan tiket contoh"
}
```

<a id="adminsubscriptionresponse"></a>
## AdminSubscriptionResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| userId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| startsAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| endsAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| grants | array<GrantResponse> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "userId": "00000000-0000-4000-8000-000000000090",
  "startsAt": "2026-11-20T07:00:00Z",
  "endsAt": "2026-11-20T07:00:00Z",
  "status": "ACTIVE",
  "grants": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "orderId": "00000000-0000-4000-8000-000000000090",
      "startsAt": "2026-11-20T07:00:00Z",
      "endsAt": "2026-11-20T07:00:00Z",
      "revokedAt": "2026-11-20T07:00:00Z"
    }
  ]
}
```

<a id="adminuserresponse"></a>
## AdminUserResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| email | string | Tidak ditandai | — | Alamat email akun; bukan provider subject. |
| displayName | string | Tidak ditandai | — | Nama tampil pengguna. |
| userType | string | Tidak ditandai | — | Tipe produk; registrasi publik menghasilkan SISWA. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| roles | array<string> | Tidak ditandai | — | Daftar role aplikasi, misalnya CUSTOMER. |
| createdAt | string (date-time) | Tidak ditandai | — | Timestamp pembuatan record. |
| updatedAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000001",
  "email": "petugas@example.com",
  "displayName": "Petugas Contoh",
  "userType": "INTERNAL",
  "status": "ACTIVE",
  "roles": [
    "QUESTION_STAFF"
  ],
  "createdAt": "2026-11-20T07:00:00Z",
  "updatedAt": "2026-11-20T07:00:00Z"
}
```

<a id="amountdistribution"></a>
## AmountDistribution

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| currency | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| amountMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| currencyExponent | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| paidOrders | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "currency": "IDR",
  "amountMinor": 39000,
  "currencyExponent": 0,
  "paidOrders": 4
}
```

<a id="analyticsfunnel"></a>
## AnalyticsFunnel

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| registeredUsers | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| ordersCreated | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| ordersPaid | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "registeredUsers": 12,
  "ordersCreated": 6,
  "ordersPaid": 4
}
```

<a id="analyticsoverview"></a>
## AnalyticsOverview

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| generatedAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| from | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| to | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| timezone | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| series | array<AnalyticsPeriod> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| funnel | AnalyticsFunnel | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| amountDistribution | array<AmountDistribution> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "generatedAt": "2026-12-28T07:00:00Z",
  "from": "2026-12-01T00:00:00Z",
  "to": "2027-01-01T00:00:00Z",
  "timezone": "Asia/Jakarta",
  "series": [
    {
      "period": "2026-12-28",
      "registrations": 12,
      "ordersCreated": 6,
      "ordersPaid": 4,
      "revenue": [
        {
          "currency": "IDR",
          "amountMinor": 156000,
          "currencyExponent": 0
        }
      ]
    }
  ],
  "funnel": {
    "registeredUsers": 12,
    "ordersCreated": 6,
    "ordersPaid": 4
  },
  "amountDistribution": [
    {
      "currency": "IDR",
      "amountMinor": 39000,
      "currencyExponent": 0,
      "paidOrders": 4
    }
  ]
}
```

<a id="analyticsperiod"></a>
## AnalyticsPeriod

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| period | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| registrations | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| ordersCreated | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| ordersPaid | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| revenue | array<Money> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "period": "2026-12-28",
  "registrations": 12,
  "ordersCreated": 6,
  "ordersPaid": 4,
  "revenue": [
    {
      "currency": "IDR",
      "amountMinor": 156000,
      "currencyExponent": 0
    }
  ]
}
```

<a id="answerrequest"></a>
## AnswerRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| selectedOptionId | string \| null (uuid) | Tidak ditandai | — | UUID opsi versi soal; null berarti kosong. |
| flagged | boolean \| null | Tidak ditandai | — | Jika tidak dikirim/null, service memakai false; bukan mempertahankan flag lama. |
| expectedRevision | integer (int32) | Ya | minimum=0 | Revision yang terakhir diketahui client; >=0. |
| selectedOptionIds | array<string (uuid)> \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| response | object | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "selectedOptionId": "00000000-0000-4000-8000-000000000012",
  "flagged": false,
  "expectedRevision": 0
}
```

<a id="answerresponse"></a>
## AnswerResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| position | integer (int32) | Tidak ditandai | — | Nomor urutan mulai dari 1. |
| selectedOptionId | string \| null (uuid) | Tidak ditandai | — | UUID opsi versi soal; null berarti kosong. |
| flagged | boolean | Tidak ditandai | — | Penanda ragu; default false pada save jika dihilangkan/null. |
| revision | integer (int32) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |
| receivedAt | string (date-time) | Tidak ditandai | — | Waktu server menerima save. |
| selectedOptionIds | array<string (uuid)> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| response | JsonNode | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "position": 1,
  "selectedOptionId": "00000000-0000-4000-8000-000000000012",
  "flagged": false,
  "revision": 1,
  "receivedAt": "2026-11-19T07:01:00Z",
  "selectedOptionIds": [
    "00000000-0000-4000-8000-000000000012"
  ],
  "response": null
}
```

<a id="apierror"></a>
## ApiError

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| code | string | Ya | — | Kode error stabil untuk branching frontend, bukan status HTTP. |
| message | string | Ya | — | Pesan error aman untuk client. |
| fieldErrors | object | Ya | — | Map field request ke pesan validasi; {} bila tidak relevan. |
| requestId | string | Ya | — | Korelasi error/header/log server. |

```json
{
  "code": "REVISION_CONFLICT",
  "message": "Fetch the latest question before saving again",
  "fieldErrors": {},
  "requestId": "00000000-0000-4000-8000-000000000099"
}
```

<a id="assessmentadminrequest"></a>
## AssessmentAdminRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| examTypeId | string (uuid) \| null | Tidak ditandai | — | UUID jenis ujian. |
| title | string | Ya | minLength=0; maxLength=180 | Judul paket/blueprint. |
| durationSeconds | integer (int32) | Tidak ditandai | minimum=300; maximum=86400 | Durasi konfigurasi dalam detik. |
| scoringPolicyId | string (uuid) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| questionVersionIds | array<string (uuid)> | Tidak ditandai | minItems=12; maxItems=12 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "title": "Asesmen awal SNBT",
  "durationSeconds": 1800,
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "questionVersionIds": [
    "00000000-0000-4000-8000-000000000200",
    "00000000-0000-4000-8000-000000000201",
    "00000000-0000-4000-8000-000000000202",
    "00000000-0000-4000-8000-000000000203",
    "00000000-0000-4000-8000-000000000204",
    "00000000-0000-4000-8000-000000000205",
    "00000000-0000-4000-8000-000000000206",
    "00000000-0000-4000-8000-000000000207",
    "00000000-0000-4000-8000-000000000208",
    "00000000-0000-4000-8000-000000000209",
    "00000000-0000-4000-8000-000000000210",
    "00000000-0000-4000-8000-000000000211"
  ],
  "reason": "Isi, kunci, dan komposisi sudah diperiksa"
}
```

<a id="assessmentavailability"></a>
## AssessmentAvailability

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| ready | boolean | Tidak ditandai | — | Seluruh section mempunyai stok global minimal kebutuhan. |
| questionCount | integer (int32) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |
| durationSeconds | integer (int32) \| null | Tidak ditandai | — | Durasi konfigurasi dalam detik. |
| versionId | string (uuid) \| null | Tidak ditandai | — | UUID versi soal terbaru yang dikembalikan. |
| reasonCode | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sections | array<AssessmentSection> | Tidak ditandai | — | Rincian subtes atau section pada konteks DTO. |

```json
{
  "ready": true,
  "questionCount": 12,
  "durationSeconds": 900,
  "versionId": "00000000-0000-4000-8000-000000000151",
  "reasonCode": null,
  "sections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "name": "Penalaran Umum",
      "questionCount": 12
    }
  ]
}
```

<a id="assessmentpublishrequest"></a>
## AssessmentPublishRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| expectedRevision | integer (int64) | Ya | minimum=0 | Revision yang terakhir diketahui client; >=0. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "expectedRevision": 0,
  "reason": "Isi, kunci, dan komposisi sudah diperiksa"
}
```

<a id="assessmentquestion"></a>
## AssessmentQuestion

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| questionId | string (uuid) | Tidak ditandai | — | UUID keluarga master setelah kandidat disimpan, selain itu null. |
| questionVersionId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| position | integer (int32) | Tidak ditandai | — | Nomor urutan mulai dari 1. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| subtestName | string | Tidak ditandai | — | Nama subtes. |

```json
{
  "questionId": "00000000-0000-4000-8000-000000000220",
  "questionVersionId": "00000000-0000-4000-8000-000000000200",
  "position": 1,
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "subtestName": "Penalaran Umum"
}
```

<a id="assessmentquestioncandidate"></a>
## AssessmentQuestionCandidate

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| questionId | string (uuid) | Tidak ditandai | — | UUID keluarga master setelah kandidat disimpan, selain itu null. |
| questionVersionId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| stemText | string \| null | Tidak ditandai | — | Teks stem authoring, bukan JSON stem siswa. |
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| examType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| subtest | string | Tidak ditandai | — | Nama subtes. |
| difficulty | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sourceYear | integer (int32) \| null | Tidak ditandai | — | Tahun sumber 1900–2200 atau null. |

```json
{
  "questionId": "00000000-0000-4000-8000-000000000220",
  "questionVersionId": "00000000-0000-4000-8000-000000000200",
  "code": "Q-EXAMPLE",
  "stemText": "Berapa hasil 2 + 3?",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "examType": "SNBT",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "subtest": "Penalaran Umum",
  "difficulty": "EASY",
  "sourceYear": 2026
}
```

<a id="assessmentresult"></a>
## AssessmentResult

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| score | number \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| strengths | array<string> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| improvements | array<string> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "score": 75,
  "strengths": [
    "Penalaran Umum"
  ],
  "improvements": [
    "Penalaran Matematika"
  ]
}
```

<a id="assessmentsection"></a>
## AssessmentSection

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| name | string | Tidak ditandai | — | Nama section/subtes. |
| questionCount | integer (int32) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |

```json
{
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "name": "Penalaran Umum",
  "questionCount": 12
}
```

<a id="assessmentstatus"></a>
## AssessmentStatus

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| trackId | string (uuid) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| examTypeId | string (uuid) \| null | Tidak ditandai | — | UUID jenis ujian. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| attemptId | string (uuid) \| null | Tidak ditandai | — | UUID sesi milik akun aktif. |
| completedAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| result | AssessmentResult \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| availability | AssessmentAvailability \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| available | array<AvailableAssessment> | Tidak ditandai | — | Jumlah stok global terbit, belum mengurangi exposure personal. |

```json
{
  "trackId": "00000000-0000-4000-8000-000000000152",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "status": "COMPLETED",
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "completedAt": "2026-12-28T07:00:00Z",
  "result": {
    "score": 75,
    "strengths": [
      "Penalaran Umum"
    ],
    "improvements": [
      "Penalaran Matematika"
    ]
  },
  "availability": {
    "ready": true,
    "questionCount": 12,
    "durationSeconds": 900,
    "versionId": "00000000-0000-4000-8000-000000000151",
    "reasonCode": null,
    "sections": [
      {
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "name": "Penalaran Umum",
        "questionCount": 12
      }
    ]
  },
  "available": [
    {
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "category": "UTBK",
      "examType": "UTBK-SNBT (7 Subtes)",
      "questionCount": 12,
      "durationSeconds": 900
    }
  ]
}
```

<a id="assessmentversion"></a>
## AssessmentVersion

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| trackId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| examTypeCode | string | Tidak ditandai | — | Kode jenis ujian. |
| version | integer (int32) | Tidak ditandai | — | Nomor versi positif. |
| title | string | Tidak ditandai | — | Judul paket/blueprint. |
| durationSeconds | integer (int32) | Tidak ditandai | — | Durasi konfigurasi dalam detik. |
| scoringPolicyId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| revision | integer (int64) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |
| publishedAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| questions | array<AssessmentQuestion> | Tidak ditandai | — | Navigator nomor/flag/revision, bukan isi/kunci soal. |

```json
{
  "id": "00000000-0000-4000-8000-000000000151",
  "trackId": "00000000-0000-4000-8000-000000000152",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "examTypeCode": "SNBT",
  "version": 1,
  "title": "Asesmen awal SNBT",
  "durationSeconds": 1800,
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "status": "ACTIVE",
  "revision": 1,
  "publishedAt": "2026-12-28T07:00:00Z",
  "questions": [
    {
      "questionId": "00000000-0000-4000-8000-000000000220",
      "questionVersionId": "00000000-0000-4000-8000-000000000200",
      "position": 1,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000221",
      "questionVersionId": "00000000-0000-4000-8000-000000000201",
      "position": 2,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000222",
      "questionVersionId": "00000000-0000-4000-8000-000000000202",
      "position": 3,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000223",
      "questionVersionId": "00000000-0000-4000-8000-000000000203",
      "position": 4,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000224",
      "questionVersionId": "00000000-0000-4000-8000-000000000204",
      "position": 5,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000225",
      "questionVersionId": "00000000-0000-4000-8000-000000000205",
      "position": 6,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000226",
      "questionVersionId": "00000000-0000-4000-8000-000000000206",
      "position": 7,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000227",
      "questionVersionId": "00000000-0000-4000-8000-000000000207",
      "position": 8,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000228",
      "questionVersionId": "00000000-0000-4000-8000-000000000208",
      "position": 9,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000229",
      "questionVersionId": "00000000-0000-4000-8000-000000000209",
      "position": 10,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000230",
      "questionVersionId": "00000000-0000-4000-8000-000000000210",
      "position": 11,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    },
    {
      "questionId": "00000000-0000-4000-8000-000000000231",
      "questionVersionId": "00000000-0000-4000-8000-000000000211",
      "position": 12,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum"
    }
  ]
}
```

<a id="attempthistoryresponse"></a>
## AttemptHistoryResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| tryout_id | string (uuid) | Tidak ditandai | — | ID keluarga blueprint, termasuk blueprint internal practice pada history. |
| tryout_title | string | Tidak ditandai | — | Judul blueprint saat dibaca. |
| mode | string | Tidak ditandai | — | TRYOUT atau PRACTICE. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| started_at | string (date-time) | Tidak ditandai | — | Timestamp mulai sesi. |
| finalized_at | string \| null (date-time) | Tidak ditandai | — | Timestamp finalize atau null. |
| total_score | number \| null | Tidak ditandai | — | Skor tersimpan atau null bila belum dinilai. |
| details | string \| null | Tidak ditandai | — | String JSON tersimpan atau null; lakukan parsing kedua bila ingin object. |
| topic_id | string \| null (uuid) | Tidak ditandai | — | ID topik latihan; berbeda dengan tryout_id blueprint internal. Null untuk tryout. |
| topic_name | string \| null | Tidak ditandai | — | Nama topik latihan atau null. |
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| terminal_reason | string \| null | Tidak ditandai | — | SUBMITTED / ABANDONED / TIMED_OUT; tidak sama dengan lifecycle status. |
| question_count | integer (int32) | Tidak ditandai | — | Jumlah soal per paket/topik. |
| duration_seconds | integer (int32) | Tidak ditandai | — | Durasi versi blueprint dalam detik. |

```json
{
  "id": "00000000-0000-4000-8000-000000000006",
  "tryout_id": "00000000-0000-4000-8000-000000000002",
  "tryout_title": "Tryout UTBK - Contoh",
  "mode": "TRYOUT",
  "status": "COMPLETED",
  "started_at": "2026-11-19T07:00:00Z",
  "finalized_at": "2026-11-19T07:05:00Z",
  "total_score": 33.3333,
  "details": "{\"label\":\"Indeks latihan PastiSiap; bukan skor resmi\",\"correct\":1,\"wrong\":0,\"empty\":2}",
  "topic_id": null,
  "topic_name": null,
  "category": "UTBK",
  "terminal_reason": "SUBMITTED",
  "question_count": 3,
  "duration_seconds": 5400
}
```

<a id="attemptquestionresponse"></a>
## AttemptQuestionResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| position | integer (int32) | Tidak ditandai | — | Nomor urutan mulai dari 1. |
| stem | JsonNode | Tidak ditandai | — | JSON isi soal; saat ini bentuk umum {text:...}. |
| options | array<OptionResponse> | Tidak ditandai | — | Opsi berurutan; bentuk siswa berbeda dari konten authoring. |
| selectedOptionId | string \| null | Tidak ditandai | — | UUID opsi versi soal; null berarti kosong. |
| flagged | boolean | Tidak ditandai | — | Penanda ragu; default false pada save jika dihilangkan/null. |
| revision | integer (int32) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |
| correct | boolean \| null | Tidak ditandai | — | Flag benar; pada respons siswa null sebelum scoring/ketika tidak dijawab. |
| explanation | string \| null | Tidak ditandai | — | Pembahasan; disembunyikan pada sesi aktif, dibutuhkan saat publish. |
| scope | QuestionScope | Tidak ditandai | — | Metadata subtes/topik soal tanpa kunci atau bobot. |
| images | array<QuestionImageResponse> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| answerType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| selectedOptionIds | array<string> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| response | JsonNode | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| passage | PassageResponse \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "position": 1,
  "stem": {
    "text": "Berapa hasil 2 + 3?"
  },
  "options": [
    {
      "id": "00000000-0000-4000-8000-000000000011",
      "code": "A",
      "content": {
        "text": "4"
      },
      "correct": null,
      "score": null
    },
    {
      "id": "00000000-0000-4000-8000-000000000012",
      "code": "B",
      "content": {
        "text": "5"
      },
      "correct": null,
      "score": null
    }
  ],
  "selectedOptionId": null,
  "flagged": false,
  "revision": 0,
  "correct": null,
  "explanation": null,
  "scope": {
    "subtestId": "00000000-0000-4000-8000-000000000004",
    "subtestName": "Penalaran Numerik Contoh",
    "topicId": "00000000-0000-4000-8000-000000000005",
    "topicName": "Aritmetika Dasar Contoh"
  },
  "images": [],
  "answerType": "SINGLE_CHOICE",
  "selectedOptionIds": [],
  "response": null,
  "passage": null
}
```

<a id="auditresponse"></a>
## AuditResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| actorId | string \| null (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| action | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| entityType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| entityId | string \| null (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| requestId | string \| null | Tidak ditandai | — | Korelasi error/header/log server. |
| occurredAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| before | JsonNode \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| after | JsonNode \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "actorId": "00000000-0000-4000-8000-000000000090",
  "action": "USER_STATUS_CHANGED",
  "entityType": "USER",
  "entityId": "00000000-0000-4000-8000-000000000090",
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh",
  "requestId": "example-request-id",
  "occurredAt": "2026-11-20T07:00:00Z",
  "before": {},
  "after": {}
}
```

<a id="authresponse"></a>
## AuthResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| user | UserProfileResponse | Tidak ditandai | — | Ringkasan akun tanpa hash password/token. |

```json
{
  "user": {
    "id": "00000000-0000-4000-8000-000000000001",
    "email": "siswa@example.com",
    "displayName": "Nama Siswa",
    "userType": "SISWA",
    "roles": [
      "CUSTOMER"
    ]
  }
}
```

<a id="availableassessment"></a>
## AvailableAssessment

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| examType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| questionCount | integer (int32) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |
| durationSeconds | integer (int32) | Tidak ditandai | — | Durasi konfigurasi dalam detik. |

```json
{
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "category": "UTBK",
  "examType": "UTBK-SNBT (7 Subtes)",
  "questionCount": 12,
  "durationSeconds": 900
}
```

<a id="benefits"></a>
## Benefits

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| fullLeaderboard | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "fullLeaderboard": true
}
```

<a id="billpaymentpresentation"></a>
## BillPaymentPresentation

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|

```json
{
  "type": "BILL_PAYMENT",
  "billerCode": "00000",
  "billKey": "000000000000",
  "instructions": []
}
```

<a id="blueprintdetail"></a>
## BlueprintDetail

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| blueprint | BlueprintResponse | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| versions | array<BlueprintVersion> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "blueprint": {
    "id": "00000000-0000-4000-8000-000000000002",
    "examTypeId": "00000000-0000-4000-8000-000000000025",
    "code": "TRYOUT_UTBK_01",
    "title": "Tryout UTBK 01",
    "status": "ACTIVE",
    "activeVersionId": "00000000-0000-4000-8000-000000000003",
    "packageNumber": 1,
    "editionYear": 2027,
    "description": "Paket latihan UTBK edisi 2027",
    "revision": 0
  },
  "versions": [
    {
      "id": "00000000-0000-4000-8000-000000000003",
      "version": 1,
      "status": "ACTIVE",
      "durationSeconds": 5400,
      "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
      "sections": [
        {
          "id": "00000000-0000-4000-8000-000000000023",
          "position": 1,
          "subtestId": "00000000-0000-4000-8000-000000000004",
          "subtestName": "Penalaran Numerik",
          "questionCount": 3,
          "topicId": "00000000-0000-4000-8000-000000000005",
          "sourceYear": null,
          "available": 12,
          "questionSetIds": [
            "00000000-0000-4000-8000-000000000100"
          ],
          "difficultyQuotas": [
            {
              "difficulty": "EASY",
              "count": 1
            },
            {
              "difficulty": "MEDIUM",
              "count": 2
            }
          ],
          "repeatPolicy": "UNSEEN_TODAY",
          "sources": [
            {
              "id": "00000000-0000-4000-8000-000000000100",
              "code": "UTBK_2025_A",
              "title": "Sumber UTBK 2025 paket A",
              "sourceYear": 2025,
              "status": "ACTIVE",
              "usageScope": "BOTH"
            }
          ]
        }
      ],
      "ready": true,
      "scoringPolicy": {
        "id": "00000000-0000-4000-8000-000000000070",
        "code": "BINARY_100",
        "version": 1,
        "method": "BINARY",
        "scale": 100,
        "rules": {
          "correctPoints": 1,
          "wrongPoints": 0,
          "emptyPoints": 0
        },
        "status": "ACTIVE",
        "deletable": false,
        "usage": {
          "blueprintVersions": 1,
          "assessmentVersions": 0,
          "scoreRuns": 0,
          "leaderboardCohorts": 0,
          "total": 1
        }
      }
    }
  ]
}
```

<a id="blueprintmetadatarequest"></a>
## BlueprintMetadataRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| packageNumber | integer (int32) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| editionYear | integer (int32) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| description | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| expectedRevision | integer (int64) | Ya | minimum=0 | Revision yang terakhir diketahui client; >=0. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "packageNumber": 1,
  "editionYear": 2027,
  "description": "Paket latihan UTBK edisi 2027",
  "expectedRevision": 0,
  "reason": "Pemeriksaan operasional berdasarkan tiket contoh"
}
```

<a id="blueprintrequest"></a>
## BlueprintRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| examTypeId | string (uuid) | Ya | — | UUID jenis ujian. |
| code | string | Ya | minLength=1; pattern=[A-Z][A-Z0-9_-]{1,59} | Kode resource atau kode opsi sesuai konteks. |
| title | string | Ya | minLength=0; maxLength=180 | Judul paket/blueprint. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "code": "TRYOUT_UTBK_01",
  "title": "Tryout UTBK 01",
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

<a id="blueprintresponse"></a>
## BlueprintResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| title | string | Tidak ditandai | — | Judul paket/blueprint. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| activeVersionId | string \| null (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| revision | integer (int64) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |
| packageNumber | integer (int32) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| editionYear | integer (int32) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| description | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000002",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "code": "TRYOUT_UTBK_01",
  "title": "Tryout UTBK 01",
  "status": "ACTIVE",
  "activeVersionId": "00000000-0000-4000-8000-000000000003",
  "packageNumber": 1,
  "editionYear": 2027,
  "description": "Paket latihan UTBK edisi 2027",
  "revision": 0
}
```

<a id="blueprintsection"></a>
## BlueprintSection

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| position | integer (int32) | Tidak ditandai | — | Nomor urutan mulai dari 1. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| subtestName | string | Tidak ditandai | — | Nama subtes. |
| questionCount | integer (int32) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |
| topicId | string \| null (uuid) | Tidak ditandai | — | ID topik; harus sesuai subtes. |
| sourceYear | integer \| null (int32) | Tidak ditandai | — | Tahun sumber 1900–2200 atau null. |
| available | integer (int64) | Tidak ditandai | — | Jumlah stok global terbit, belum mengurangi exposure personal. |
| questionSetIds | array<string (uuid)> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| difficultyQuotas | array<DifficultyAllocation> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| repeatPolicy | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sources | array<SourceMetadata> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000023",
  "position": 1,
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "subtestName": "Penalaran Numerik",
  "questionCount": 3,
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceYear": null,
  "available": 12,
  "questionSetIds": [
    "00000000-0000-4000-8000-000000000100"
  ],
  "difficultyQuotas": [
    {
      "difficulty": "EASY",
      "count": 1
    },
    {
      "difficulty": "MEDIUM",
      "count": 2
    }
  ],
  "repeatPolicy": "UNSEEN_TODAY",
  "sources": [
    {
      "id": "00000000-0000-4000-8000-000000000100",
      "code": "UTBK_2025_A",
      "title": "Sumber UTBK 2025 paket A",
      "sourceYear": 2025,
      "status": "ACTIVE",
      "usageScope": "BOTH"
    }
  ]
}
```

<a id="blueprintstatusrequest"></a>
## BlueprintStatusRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| status | string | Ya | minLength=1; pattern=ACTIVE\|ARCHIVED | Status resource; baca state machine sesuai attempt/batch/job. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| expectedRevision | integer (int64) | Ya | minimum=0 | Revision yang terakhir diketahui client; >=0. |

```json
{
  "status": "ARCHIVED",
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh",
  "expectedRevision": 0
}
```

<a id="blueprintversion"></a>
## BlueprintVersion

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| version | integer (int32) | Tidak ditandai | — | Nomor versi positif. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| durationSeconds | integer (int32) | Tidak ditandai | — | Durasi konfigurasi dalam detik. |
| scoringPolicyId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sections | array<BlueprintSection> | Tidak ditandai | — | Rincian subtes atau section pada konteks DTO. |
| ready | boolean | Tidak ditandai | — | Seluruh section mempunyai stok global minimal kebutuhan. |
| scoringPolicy | PolicyResponse | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000003",
  "version": 1,
  "status": "ACTIVE",
  "durationSeconds": 5400,
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "sections": [
    {
      "id": "00000000-0000-4000-8000-000000000023",
      "position": 1,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Numerik",
      "questionCount": 3,
      "topicId": "00000000-0000-4000-8000-000000000005",
      "sourceYear": null,
      "available": 12,
      "questionSetIds": [
        "00000000-0000-4000-8000-000000000100"
      ],
      "difficultyQuotas": [
        {
          "difficulty": "EASY",
          "count": 1
        },
        {
          "difficulty": "MEDIUM",
          "count": 2
        }
      ],
      "repeatPolicy": "UNSEEN_TODAY",
      "sources": [
        {
          "id": "00000000-0000-4000-8000-000000000100",
          "code": "UTBK_2025_A",
          "title": "Sumber UTBK 2025 paket A",
          "sourceYear": 2025,
          "status": "ACTIVE",
          "usageScope": "BOTH"
        }
      ]
    }
  ],
  "ready": true,
  "scoringPolicy": {
    "id": "00000000-0000-4000-8000-000000000070",
    "code": "BINARY_100",
    "version": 1,
    "method": "BINARY",
    "scale": 100,
    "rules": {
      "correctPoints": 1,
      "wrongPoints": 0,
      "emptyPoints": 0
    },
    "status": "ACTIVE",
    "deletable": false,
    "usage": {
      "blueprintVersions": 1,
      "assessmentVersions": 0,
      "scoreRuns": 0,
      "leaderboardCohorts": 0,
      "total": 1
    }
  }
}
```

<a id="blueprintversionrequest"></a>
## BlueprintVersionRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| durationSeconds | integer (int32) | Tidak ditandai | minimum=60; maximum=86400 | Durasi konfigurasi dalam detik. |
| scoringPolicyId | string (uuid) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sections | array<SectionRequest> | Ya | minItems=0; maxItems=30 | Rincian subtes atau section pada konteks DTO. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "durationSeconds": 5400,
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "sections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "questionCount": 3,
      "topicId": "00000000-0000-4000-8000-000000000005",
      "sourceYear": null,
      "questionSetIds": [
        "00000000-0000-4000-8000-000000000100"
      ],
      "difficultyQuotas": [
        {
          "difficulty": "EASY",
          "count": 1
        },
        {
          "difficulty": "MEDIUM",
          "count": 2
        }
      ],
      "repeatPolicy": "UNSEEN_TODAY"
    }
  ],
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

<a id="blueprintvisibility"></a>
## BlueprintVisibility

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| blueprintId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| activeVersionId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| revision | integer (int64) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |
| visibleInCatalog | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| globalPoolReady | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| personallyChecked | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reasons | array<string> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sections | array<SectionReadiness> | Tidak ditandai | — | Rincian subtes atau section pada konteks DTO. |

```json
{
  "blueprintId": "00000000-0000-4000-8000-000000000002",
  "activeVersionId": "00000000-0000-4000-8000-000000000003",
  "revision": 4,
  "visibleInCatalog": true,
  "globalPoolReady": true,
  "personallyChecked": false,
  "reasons": [],
  "sections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum",
      "questionCount": 2,
      "available": 30,
      "shortage": 0,
      "reasons": [],
      "sources": [
        {
          "id": "00000000-0000-4000-8000-000000000026",
          "code": "UTBK_2025_A",
          "title": "Sumber UTBK 2025 Paket A",
          "sourceYear": 2025,
          "status": "ACTIVE",
          "usageScope": "BOTH"
        }
      ],
      "requestedDifficultyTotal": 2,
      "difficultyQuotasValid": true,
      "difficultyReadiness": [
        {
          "difficulty": "EASY",
          "requested": 1,
          "available": 12,
          "shortage": 0
        },
        {
          "difficulty": "MEDIUM",
          "requested": 1,
          "available": 10,
          "shortage": 0
        },
        {
          "difficulty": "HARD",
          "requested": 0,
          "available": 8,
          "shortage": 0
        }
      ]
    }
  ]
}
```

<a id="bulkpublishitem"></a>
## BulkPublishItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| questionId | string (uuid) | Ya | — | UUID keluarga master setelah kandidat disimpan, selain itu null. |
| expectedVersionId | string (uuid) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| expectedRevision | integer (int64) | Ya | minimum=0 | Revision yang terakhir diketahui client; >=0. |

```json
{
  "questionId": "00000000-0000-4000-8000-000000000007",
  "expectedVersionId": "00000000-0000-4000-8000-000000000008",
  "expectedRevision": 2
}
```

<a id="bulkpublishrequest"></a>
## BulkPublishRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<BulkPublishItem> | Ya | minItems=0; maxItems=100 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "items": [
    {
      "questionId": "00000000-0000-4000-8000-000000000007",
      "expectedVersionId": "00000000-0000-4000-8000-000000000008",
      "expectedRevision": 2
    }
  ],
  "reason": "Isi, kunci, dan komposisi sudah diperiksa"
}
```

<a id="bulkpublishresponse"></a>
## BulkPublishResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| operationId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| replayed | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| items | array<StaffQuestionResponse> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "operationId": "00000000-0000-4000-8000-000000000153",
  "replayed": false,
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000007",
      "versionId": "00000000-0000-4000-8000-000000000008",
      "code": "Q-00000000-0000-4000-8000-000000000007",
      "version": 1,
      "status": "PUBLISHED",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "topicId": "00000000-0000-4000-8000-000000000005",
      "sourceYear": 2026,
      "sourceTitle": "Contoh PDF PastiSiap",
      "sourcePage": 1,
      "content": {
        "stemText": "Berapa hasil 2 + 3?",
        "options": [
          {
            "code": "A",
            "text": "4",
            "correct": false,
            "weight": 0
          },
          {
            "code": "B",
            "text": "5",
            "correct": true,
            "weight": 1
          }
        ],
        "explanation": "Dua ditambah tiga sama dengan lima.",
        "shuffleAllowed": false,
        "images": [],
        "answerType": "SINGLE_CHOICE",
        "answerPayload": null,
        "passage": null
      }
    }
  ]
}
```

<a id="candidatecorrection"></a>
## CandidateCorrection

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| sourceItemCode | string | Ya | minLength=1; pattern=[A-Za-z0-9][A-Za-z0-9_.-]{0,79} | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| topicId | string \| null (uuid) | Tidak ditandai | — | ID topik; harus sesuai subtes. |
| difficulty | string | Ya | minLength=1; pattern=EASY\|MEDIUM\|HARD | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| content | QuestionContent | Ya | — | JSON konten opsi siswa atau QuestionContent authoring sesuai DTO. |

```json
{
  "sourceItemCode": "PU_Q001",
  "topicId": null,
  "difficulty": "MEDIUM",
  "content": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  }
}
```

<a id="candidatepage"></a>
## CandidatePage

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<ExcelCandidate> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |
| summary | CandidateSummary | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000103",
      "sheetId": "00000000-0000-4000-8000-000000000102",
      "sheetName": "NUMERIK",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "sourceRow": 2,
      "sourceItemCode": "PU_Q001",
      "topicId": null,
      "difficulty": "MEDIUM",
      "extractedContent": {
        "stemText": "Berapa hasil 2 + 3?",
        "options": [
          {
            "code": "A",
            "text": "4",
            "correct": false,
            "weight": 0
          },
          {
            "code": "B",
            "text": "5",
            "correct": true,
            "weight": 1
          }
        ],
        "explanation": "Dua ditambah tiga sama dengan lima.",
        "shuffleAllowed": false,
        "images": [],
        "answerType": "SINGLE_CHOICE",
        "answerPayload": null,
        "passage": null
      },
      "draftContent": null,
      "validationErrors": [],
      "expectedVersionId": null,
      "resolvedQuestionId": null,
      "resolvedVersionId": null,
      "validationIssues": []
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20,
  "summary": {
    "validCount": 1,
    "invalidCount": 0,
    "savedCount": 0,
    "unsavedCount": 1
  }
}
```

<a id="candidateresponse"></a>
## CandidateResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | UUID kandidat, bukan questionId atau batchId. |
| sourcePage | integer (int32) | Tidak ditandai | — | Halaman sumber mulai 1 atau null pada input manual. |
| sourceItemNo | integer (int32) | Tidak ditandai | — | Nomor asal yang dinormalisasi per halaman untuk dedup kandidat. |
| extractedContent | QuestionContent | Tidak ditandai | — | Konten ekstraksi asli; bisa tidak lengkap. |
| draftContent | QuestionContent \| null | Tidak ditandai | — | Koreksi petugas atau null jika belum dikoreksi. |
| validationErrors | array<string> | Tidak ditandai | — | Kode kekurangan/ambiguity kandidat; [] berarti lengkap menurut validator. |
| questionId | string \| null (uuid) | Tidak ditandai | — | UUID keluarga master setelah kandidat disimpan, selain itu null. |

```json
{
  "id": "00000000-0000-4000-8000-000000000022",
  "sourcePage": 1,
  "sourceItemNo": 1,
  "extractedContent": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  },
  "draftContent": null,
  "validationErrors": [],
  "questionId": null
}
```

<a id="candidatesummary"></a>
## CandidateSummary

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| validCount | integer (int64) | Tidak ditandai | — | Kandidat tanpa validationErrors. |
| invalidCount | integer (int64) | Tidak ditandai | — | Kandidat yang masih mempunyai error. |
| savedCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| unsavedCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "validCount": 1,
  "invalidCount": 0,
  "savedCount": 0,
  "unsavedCount": 1
}
```

<a id="categoryquery"></a>
## CategoryQuery

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |

```json
{
  "category": "UTBK"
}
```

<a id="categoryrequest"></a>
## CategoryRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| code | string | Ya | minLength=1; pattern=[A-Z][A-Z0-9_]{1,39} | Kode resource atau kode opsi sesuai konteks. |
| name | string | Ya | minLength=0; maxLength=120 | Nama section/subtes. |
| active | boolean | Ya | — | Hak/grant masih berlaku saat server membaca. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "code": "UTBK",
  "name": "Ujian Tulis Berbasis Komputer",
  "active": true,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

<a id="checkoutrequest"></a>
## CheckoutRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| planId | string (uuid) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| paymentMethod | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| voucherCode | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "planId": "00000000-0000-4000-8000-000000000060",
  "paymentMethod": "QRIS",
  "voucherCode": "HEMAT10"
}
```

<a id="checkoutsession"></a>
## CheckoutSession

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| planId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| planCode | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| planName | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| planMonths | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| paymentMethod | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| paymentFlow | string | Tidak ditandai | enum=SNAP_REDIRECT/CORE_API | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| amountMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| currency | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| provider | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| providerReference | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| snapToken | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| redirectUrl | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| expiresAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| presentation | object \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| createdAt | string (date-time) | Tidak ditandai | — | Timestamp pembuatan record. |
| voucher | VoucherDiscount \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000140",
  "status": "PENDING",
  "planId": "00000000-0000-4000-8000-000000000060",
  "planCode": "PREMIUM_MONTH_R1",
  "planName": "Premium 1 bulan",
  "planMonths": 1,
  "paymentMethod": "QRIS",
  "paymentFlow": "CORE_API",
  "amountMinor": 29000,
  "currency": "IDR",
  "provider": "MIDTRANS",
  "providerReference": "00000000-0000-4000-8000-000000000140",
  "snapToken": null,
  "redirectUrl": null,
  "expiresAt": "2026-12-29T07:00:00Z",
  "presentation": {
    "type": "QR_CODE",
    "imageUrl": "/api/v1/checkout-sessions/00000000-0000-4000-8000-000000000140/qr",
    "downloadUrl": "/api/v1/checkout-sessions/00000000-0000-4000-8000-000000000140/qr?download=true",
    "instructions": []
  },
  "createdAt": "2026-12-28T07:00:00Z",
  "voucher": {
    "code": "HEMAT10",
    "originalAmountMinor": 39000,
    "discountMinor": 10000
  }
}
```

<a id="cohort"></a>
## Cohort

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| title | string | Tidak ditandai | — | Judul paket/blueprint. |
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| formId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| scoringPolicyId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| periodStart | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| periodEnd | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| attemptPolicy | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| ended | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| cohortType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| eventStatus | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| registrationStart | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| registrationEnd | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| attemptStart | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| attemptEnd | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| publicationAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000061",
  "title": "Tryout UTBK Contoh",
  "category": "UTBK",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "formId": "00000000-0000-4000-8000-000000000062",
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "periodStart": "2026-11-01T00:00:00Z",
  "periodEnd": "2026-12-01T00:00:00Z",
  "attemptPolicy": "BEST",
  "ended": false,
  "cohortType": "WEEKLY_PERFORMANCE",
  "code": "UTBK_2026_11",
  "eventStatus": "OPEN",
  "registrationStart": null,
  "registrationEnd": null,
  "attemptStart": null,
  "attemptEnd": null,
  "publicationAt": null
}
```

<a id="collectionsummary"></a>
## CollectionSummary

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| originalName | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sourceTitle | string | Tidak ditandai | — | Nama sumber/provenance, maksimal 180 karakter input. |
| uploader | UploadUploader | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| createdAt | string (date-time) | Tidak ditandai | — | Timestamp pembuatan record. |
| revision | integer (int64) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |
| snapshotToken | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| invalidUnsavedCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| validUnsavedCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| draftCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| publishedCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| poolEligibleCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000020",
  "originalName": "SNBT_TO9.xlsx",
  "sourceTitle": "SNBT TO9",
  "uploader": {
    "id": "00000000-0000-4000-8000-000000000001",
    "displayName": "Tim Konten"
  },
  "createdAt": "2026-11-22T01:00:00Z",
  "revision": 3,
  "snapshotToken": "upload:3:summary",
  "invalidUnsavedCount": 4,
  "validUnsavedCount": 12,
  "draftCount": 8,
  "publishedCount": 96,
  "poolEligibleCount": 92
}
```

<a id="compositionpreview"></a>
## CompositionPreview

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| blueprintId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| durationSeconds | integer (int32) | Tidak ditandai | — | Durasi konfigurasi dalam detik. |
| scoringPolicy | PolicyResponse | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| ready | boolean | Tidak ditandai | — | Seluruh section mempunyai stok global minimal kebutuhan. |
| validationIssues | array<string> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sections | array<SectionReadiness> | Tidak ditandai | — | Rincian subtes atau section pada konteks DTO. |

```json
{
  "blueprintId": "00000000-0000-4000-8000-000000000002",
  "durationSeconds": 600,
  "scoringPolicy": {
    "id": "00000000-0000-4000-8000-000000000070",
    "code": "BINARY_100",
    "version": 1,
    "method": "BINARY",
    "scale": 100,
    "rules": {
      "correctPoints": 1,
      "wrongPoints": 0,
      "emptyPoints": 0
    },
    "status": "ACTIVE",
    "deletable": false,
    "usage": {
      "blueprintVersions": 1,
      "assessmentVersions": 0,
      "scoreRuns": 0,
      "leaderboardCohorts": 0,
      "total": 1
    }
  },
  "ready": true,
  "validationIssues": [],
  "sections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum",
      "questionCount": 2,
      "available": 30,
      "shortage": 0,
      "reasons": [],
      "sources": [
        {
          "id": "00000000-0000-4000-8000-000000000026",
          "code": "UTBK_2025_A",
          "title": "Sumber UTBK 2025 Paket A",
          "sourceYear": 2025,
          "status": "ACTIVE",
          "usageScope": "BOTH"
        }
      ],
      "requestedDifficultyTotal": 2,
      "difficultyQuotasValid": true,
      "difficultyReadiness": [
        {
          "difficulty": "EASY",
          "requested": 1,
          "available": 12,
          "shortage": 0
        },
        {
          "difficulty": "MEDIUM",
          "requested": 1,
          "available": 10,
          "shortage": 0
        },
        {
          "difficulty": "HARD",
          "requested": 0,
          "available": 8,
          "shortage": 0
        }
      ]
    }
  ]
}
```

<a id="contentaudit"></a>
## ContentAudit

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| actorId | string \| null (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| action | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| entityId | string \| null (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| requestId | string \| null | Tidak ditandai | — | Korelasi error/header/log server. |
| occurredAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "actorId": "00000000-0000-4000-8000-000000000090",
  "action": "USER_STATUS_CHANGED",
  "entityId": "00000000-0000-4000-8000-000000000090",
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh",
  "requestId": "example-request-id",
  "occurredAt": "2026-11-20T07:00:00Z"
}
```

<a id="coursecontext"></a>
## CourseContext

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| title | string | Tidak ditandai | — | Judul sesi yang dibaca dari keluarga blueprint terkait. |
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| examType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| topicId | string \| null (uuid) | Tidak ditandai | — | ID topik asal pada practice; gunakan untuk link detail latihan, bukan tryoutId internal. |
| topicName | string \| null | Tidak ditandai | — | Nama topik; null jika tidak ada. |
| sections | array<SessionSection> | Tidak ditandai | — | Nama dan jumlah soal subtes dari versi blueprint sesi, bukan versi katalog aktif terbaru. |

```json
{
  "title": "Tryout UTBK - Contoh",
  "category": "UTBK",
  "examType": "Tes Numerik Contoh",
  "topicId": null,
  "topicName": null,
  "sections": [
    {
      "position": 1,
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "name": "Penalaran Numerik Contoh",
      "questionCount": 3
    }
  ]
}
```

<a id="createeventrequest"></a>
## CreateEventRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| code | string | Ya | minLength=0; maxLength=80 | Kode resource atau kode opsi sesuai konteks. |
| title | string | Ya | minLength=0; maxLength=180 | Judul paket/blueprint. |
| formId | string (uuid) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| scoringPolicyId | string (uuid) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| registrationStart | string (date-time) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| registrationEnd | string (date-time) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| attemptStart | string (date-time) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| attemptEnd | string (date-time) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| publicationAt | string (date-time) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "code": "EVENT_UTBK_2027_01",
  "title": "Event UTBK Januari",
  "formId": "00000000-0000-4000-8000-000000000062",
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "registrationStart": "2027-01-01T00:00:00Z",
  "registrationEnd": "2027-01-05T00:00:00Z",
  "attemptStart": "2027-01-05T01:00:00Z",
  "attemptEnd": "2027-01-07T00:00:00Z",
  "publicationAt": "2027-01-08T00:00:00Z"
}
```

<a id="createquestionrequest"></a>
## CreateQuestionRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| subtestId | string (uuid) | Ya | — | UUID subtes dalam lingkup exam type. |
| topicId | string \| null (uuid) | Tidak ditandai | — | ID topik; harus sesuai subtes. |
| sourceTitle | string | Ya | minLength=0; maxLength=180 | Nama sumber/provenance, maksimal 180 karakter input. |
| sourceYear | integer \| null (int32) | Tidak ditandai | minimum=1900; maximum=2200 | Tahun sumber 1900–2200 atau null. |
| content | QuestionContent | Ya | — | JSON konten opsi siswa atau QuestionContent authoring sesuai DTO. |
| usageScope | string | Tidak ditandai | pattern=PRACTICE\|TRYOUT\|BOTH | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceTitle": "Soal manual contoh",
  "sourceYear": 2026,
  "content": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  },
  "usageScope": "TRYOUT"
}
```

<a id="createreleaserequest"></a>
## CreateReleaseRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| questionIds | array<string (uuid)> | Tidak ditandai | minItems=0; maxItems=2000 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "questionIds": [
    "00000000-0000-4000-8000-000000000007"
  ],
  "reason": "Isi, kunci, dan komposisi sudah diperiksa"
}
```

<a id="createvoucherrequest"></a>
## CreateVoucherRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| code | string | Ya | minLength=0; maxLength=40 | Kode resource atau kode opsi sesuai konteks. |
| planId | string (uuid) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| discountMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| startsAt | string (date-time) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| endsAt | string (date-time) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| totalQuota | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| perAccountLimit | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| active | boolean | Ya | — | Hak/grant masih berlaku saat server membaca. |
| showToStudents | boolean \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| showBanner | boolean \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| showPopup | boolean \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| repeatAfterDays | integer \| null (int32) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "code": "HEMAT10",
  "planId": "00000000-0000-4000-8000-000000000060",
  "discountMinor": 10000,
  "startsAt": "2026-12-28T07:00:00Z",
  "endsAt": "2027-01-31T16:59:59Z",
  "totalQuota": 100,
  "perAccountLimit": 1,
  "active": true,
  "showToStudents": true,
  "showBanner": true,
  "showPopup": true,
  "repeatAfterDays": 3,
  "reason": "Promo akhir tahun yang sudah disetujui"
}
```

<a id="createweeklychallengerequest"></a>
## CreateWeeklyChallengeRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| code | string | Ya | minLength=0; maxLength=80 | Kode resource atau kode opsi sesuai konteks. |
| title | string | Ya | minLength=0; maxLength=180 | Judul paket/blueprint. |
| formSetId | string (uuid) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| registrationStart | string (date-time) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| registrationEnd | string (date-time) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| attemptStart | string (date-time) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| attemptEnd | string (date-time) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| publicationAt | string (date-time) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "code": "WEEKLY_2027_W01",
  "title": "Tantangan minggu ke-1",
  "formSetId": "00000000-0000-4000-8000-000000000155",
  "registrationStart": "2027-01-01T00:00:00Z",
  "registrationEnd": "2027-01-05T00:00:00Z",
  "attemptStart": "2027-01-05T01:00:00Z",
  "attemptEnd": "2027-01-07T00:00:00Z",
  "publicationAt": "2027-01-08T00:00:00Z"
}
```

<a id="csrfresponse"></a>
## CsrfResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| headerName | string | Tidak ditandai | — | Nama header yang harus dipakai untuk CSRF. |
| token | string | Tidak ditandai | — | Token CSRF yang terikat session; jangan dicatat ke log. |

```json
{
  "headerName": "X-CSRF-TOKEN",
  "token": "example-csrf-token"
}
```

<a id="dailygoal"></a>
## DailyGoal

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| targetQuestions | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| answeredQuestions | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| completed | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "targetQuestions": 30,
  "answeredQuestions": 12,
  "completed": false
}
```

<a id="dailystudygoal"></a>
## DailyStudyGoal

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| date | string (date) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| targetMinutes | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| completedSeconds | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| completedMinutes | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| percentage | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| completed | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| rewardEligible | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "date": "2026-12-28",
  "targetMinutes": 20,
  "completedSeconds": 900,
  "completedMinutes": 15,
  "percentage": 75,
  "completed": false,
  "rewardEligible": false
}
```

<a id="dashboard"></a>
## Dashboard

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| generatedAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| from | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| to | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| activeAccounts | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| newAccounts | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| completedSessions | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| publishedQuestions | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| failedJobs | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| pendingImports | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| storedFiles | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| storedBytes | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| revenue | array<Revenue> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| paymentProviderConfigured | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "generatedAt": "2026-11-20T07:00:00Z",
  "from": "2026-11-20T07:00:00Z",
  "to": "2026-11-20T07:00:00Z",
  "activeAccounts": 1,
  "newAccounts": 1,
  "completedSessions": 1,
  "publishedQuestions": 1,
  "failedJobs": 1,
  "pendingImports": 1,
  "storedFiles": 1,
  "storedBytes": 1,
  "revenue": [
    {
      "currency": "IDR",
      "paidGrossMinor": 50000,
      "refundedMinor": 0,
      "netMinor": 50000,
      "pendingOrders": 1
    }
  ],
  "paymentProviderConfigured": false
}
```

<a id="difficultyallocation"></a>
## DifficultyAllocation

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| difficulty | string | Ya | minLength=1; pattern=EASY\|MEDIUM\|HARD | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| count | integer (int32) | Tidak ditandai | minimum=1; maximum=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "difficulty": "EASY",
  "count": 1
}
```

<a id="difficultyreadiness"></a>
## DifficultyReadiness

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| difficulty | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| requested | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| available | integer (int64) | Tidak ditandai | — | Jumlah stok global terbit, belum mengurangi exposure personal. |
| shortage | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "difficulty": "Contoh",
  "requested": 1,
  "available": 1,
  "shortage": 1
}
```

<a id="draftrequest"></a>
## DraftRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| expectedVersionId | string (uuid) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| expectedRevision | integer (int64) | Ya | minimum=0 | Revision yang terakhir diketahui client; >=0. |
| content | QuestionContent | Ya | — | JSON konten opsi siswa atau QuestionContent authoring sesuai DTO. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "expectedVersionId": "00000000-0000-4000-8000-000000000008",
  "expectedRevision": 0,
  "content": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  },
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

<a id="draftview"></a>
## DraftView

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| question | StaffQuestionResponse | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| revision | integer (int64) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |

```json
{
  "question": {
    "id": "00000000-0000-4000-8000-000000000007",
    "versionId": "00000000-0000-4000-8000-000000000008",
    "code": "Q-00000000-0000-4000-8000-000000000007",
    "version": 1,
    "status": "DRAFT",
    "subtestId": "00000000-0000-4000-8000-000000000004",
    "topicId": "00000000-0000-4000-8000-000000000005",
    "sourceYear": 2026,
    "sourceTitle": "Contoh PDF PastiSiap",
    "sourcePage": 1,
    "content": {
      "stemText": "Berapa hasil 2 + 3?",
      "options": [
        {
          "code": "A",
          "text": "4",
          "correct": false,
          "weight": 0
        },
        {
          "code": "B",
          "text": "5",
          "correct": true,
          "weight": 1
        }
      ],
      "explanation": "Dua ditambah tiga sama dengan lima.",
      "shuffleAllowed": false,
      "images": [],
      "answerType": "SINGLE_CHOICE",
      "answerPayload": null,
      "passage": null
    }
  },
  "revision": 0
}
```

<a id="eventattempt"></a>
## EventAttempt

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| attemptId | string (uuid) | Tidak ditandai | — | UUID sesi milik akun aktif. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| startedAt | string (date-time) | Tidak ditandai | — | Timestamp mulai server. |
| deadlineAt | string (date-time) | Tidak ditandai | — | Deadline server yang otoritatif. |
| formId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "status": "IN_PROGRESS",
  "startedAt": "2027-01-05T02:00:00Z",
  "deadlineAt": "2027-01-05T03:30:00Z",
  "formId": "00000000-0000-4000-8000-000000000062"
}
```

<a id="ewalletpresentation"></a>
## EWalletPresentation

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|

```json
{
  "type": "E_WALLET",
  "wallet": "GOPAY",
  "deeplinkUrl": "https://example.com/pay",
  "fallbackUrl": null,
  "instructions": []
}
```

<a id="examtyperequest"></a>
## ExamTypeRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| categoryId | string (uuid) | Ya | — | UUID kategori. |
| code | string | Ya | minLength=1; pattern=[A-Z][A-Z0-9_]{1,39} | Kode resource atau kode opsi sesuai konteks. |
| name | string | Ya | minLength=0; maxLength=120 | Nama section/subtes. |
| active | boolean | Ya | — | Hak/grant masih berlaku saat server membaca. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "categoryId": "00000000-0000-4000-8000-000000000024",
  "code": "TPS",
  "name": "Tes Potensi Skolastik",
  "active": true,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

<a id="excelcandidate"></a>
## ExcelCandidate

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| sheetId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sheetName | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| sourceRow | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sourceItemCode | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| topicId | string \| null (uuid) | Tidak ditandai | — | ID topik; harus sesuai subtes. |
| difficulty | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| extractedContent | QuestionContent | Tidak ditandai | — | Konten ekstraksi asli; bisa tidak lengkap. |
| draftContent | QuestionContent \| null | Tidak ditandai | — | Koreksi petugas atau null jika belum dikoreksi. |
| validationErrors | array<string> | Tidak ditandai | — | Kode kekurangan/ambiguity kandidat; [] berarti lengkap menurut validator. |
| expectedVersionId | string \| null (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| resolvedQuestionId | string \| null (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| resolvedVersionId | string \| null (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| validationIssues | array<ValidationIssue> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000103",
  "sheetId": "00000000-0000-4000-8000-000000000102",
  "sheetName": "NUMERIK",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "sourceRow": 2,
  "sourceItemCode": "PU_Q001",
  "topicId": null,
  "difficulty": "MEDIUM",
  "extractedContent": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  },
  "draftContent": null,
  "validationErrors": [],
  "expectedVersionId": null,
  "resolvedQuestionId": null,
  "resolvedVersionId": null,
  "validationIssues": []
}
```

<a id="finalizerequest"></a>
## FinalizeRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| abandon | boolean \| null | Tidak ditandai | — | true untuk abandon; false/null/body kosong untuk submit. |

```json
{
  "abandon": false
}
```

<a id="formitem"></a>
## FormItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| position | integer (int32) | Tidak ditandai | — | Nomor urutan mulai dari 1. |
| sectionId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| questionId | string (uuid) | Tidak ditandai | — | UUID keluarga master setelah kandidat disimpan, selain itu null. |
| questionVersionId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| difficulty | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| answerType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "position": 1,
  "sectionId": "00000000-0000-4000-8000-000000000023",
  "questionId": "00000000-0000-4000-8000-000000000007",
  "questionVersionId": "00000000-0000-4000-8000-000000000008",
  "difficulty": "EASY",
  "answerType": "SINGLE_CHOICE"
}
```

<a id="formsetresponse"></a>
## FormSetResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| blueprintId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| blueprintVersionId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| deliveryMode | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| variantCount | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| compositionSignature | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| generationSeed | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| createdBy | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| createdAt | string (date-time) | Tidak ditandai | — | Timestamp pembuatan record. |
| publishedAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| forms | array<GeneratedForm> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000155",
  "blueprintId": "00000000-0000-4000-8000-000000000002",
  "blueprintVersionId": "00000000-0000-4000-8000-000000000003",
  "deliveryMode": "BALANCED_VARIANTS",
  "variantCount": 2,
  "compositionSignature": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
  "generationSeed": "tantangan-2026-w53",
  "status": "PUBLISHED",
  "createdBy": "00000000-0000-4000-8000-000000000001",
  "createdAt": "2026-12-28T07:00:00Z",
  "publishedAt": "2026-12-28T07:00:00Z",
  "forms": [
    {
      "id": "00000000-0000-4000-8000-000000000154",
      "variantNumber": 1,
      "label": "FS-00000000-V1",
      "status": "PUBLISHED",
      "compositionSignature": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
      "items": [
        {
          "position": 1,
          "sectionId": "00000000-0000-4000-8000-000000000023",
          "questionId": "00000000-0000-4000-8000-000000000007",
          "questionVersionId": "00000000-0000-4000-8000-000000000008",
          "difficulty": "EASY",
          "answerType": "SINGLE_CHOICE"
        }
      ]
    },
    {
      "id": "00000000-0000-4000-8000-000000000156",
      "variantNumber": 2,
      "label": "FS-00000000-V2",
      "status": "PUBLISHED",
      "compositionSignature": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
      "items": [
        {
          "position": 1,
          "sectionId": "00000000-0000-4000-8000-000000000023",
          "questionId": "00000000-0000-4000-8000-000000000157",
          "questionVersionId": "00000000-0000-4000-8000-000000000158",
          "difficulty": "EASY",
          "answerType": "SINGLE_CHOICE"
        }
      ]
    }
  ]
}
```

<a id="generatedform"></a>
## GeneratedForm

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| variantNumber | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| label | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| compositionSignature | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| items | array<FormItem> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000154",
  "variantNumber": 1,
  "label": "FS-00000000-V1",
  "status": "PUBLISHED",
  "compositionSignature": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
  "items": [
    {
      "position": 1,
      "sectionId": "00000000-0000-4000-8000-000000000023",
      "questionId": "00000000-0000-4000-8000-000000000007",
      "questionVersionId": "00000000-0000-4000-8000-000000000008",
      "difficulty": "EASY",
      "answerType": "SINGLE_CHOICE"
    }
  ]
}
```

<a id="generateformsetrequest"></a>
## GenerateFormSetRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| deliveryMode | string | Ya | minLength=1; pattern=FIXED_FORM\|BALANCED_VARIANTS | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| variantCount | integer (int32) | Tidak ditandai | minimum=1; maximum=20 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| generationSeed | string | Ya | minLength=0; maxLength=120 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "deliveryMode": "BALANCED_VARIANTS",
  "variantCount": 2,
  "generationSeed": "tantangan-2026-w53",
  "reason": "Isi, kunci, dan komposisi sudah diperiksa"
}
```

<a id="goalconfiguration"></a>
## GoalConfiguration

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| membershipTier | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| dailyTargetQuestions | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| dailyTargetMinutes | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| weeklyTargetSessions | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| version | integer (int32) | Tidak ditandai | — | Nomor versi positif. |
| active | boolean | Tidak ditandai | — | Hak/grant masih berlaku saat server membaca. |

```json
{
  "membershipTier": "FREE",
  "dailyTargetQuestions": 20,
  "dailyTargetMinutes": 20,
  "weeklyTargetSessions": 5,
  "version": 2,
  "active": true
}
```

<a id="goalconfigurationrequest"></a>
## GoalConfigurationRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| membershipTier | string | Tidak ditandai | pattern=FREE\|PREMIUM | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| dailyTargetQuestions | integer (int32) | Tidak ditandai | minimum=1; maximum=1000 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| dailyTargetMinutes | integer (int32) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| weeklyTargetSessions | integer (int32) | Tidak ditandai | minimum=1; maximum=100 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "membershipTier": "FREE",
  "dailyTargetQuestions": 20,
  "dailyTargetMinutes": 20,
  "weeklyTargetSessions": 5,
  "reason": "Pemeriksaan operasional berdasarkan tiket contoh"
}
```

<a id="grantresponse"></a>
## GrantResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| orderId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| startsAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| endsAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| revokedAt | string \| null (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "orderId": "00000000-0000-4000-8000-000000000090",
  "startsAt": "2026-11-20T07:00:00Z",
  "endsAt": "2026-11-20T07:00:00Z",
  "revokedAt": "2026-11-20T07:00:00Z"
}
```

<a id="historyentry"></a>
## HistoryEntry

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| attemptId | string (uuid) | Tidak ditandai | — | UUID sesi milik akun aktif. |
| tryoutId | string (uuid) | Tidak ditandai | — | ID blueprint/package; pada practice menunjuk blueprint internal. |
| title | string | Tidak ditandai | — | Judul paket/blueprint. |
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| mode | string | Tidak ditandai | — | TRYOUT atau PRACTICE. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| terminalReason | string \| null | Tidak ditandai | — | null, SUBMITTED, ABANDONED atau TIMED_OUT. |
| topicId | string \| null (uuid) | Tidak ditandai | — | ID topik; harus sesuai subtes. |
| topicName | string \| null | Tidak ditandai | — | Nama topik; null jika tidak ada. |
| startedAt | string (date-time) | Tidak ditandai | — | Timestamp mulai server. |
| finalizedAt | string \| null (date-time) | Tidak ditandai | — | Timestamp finalize server; null sebelum sesi ditutup. |
| totalScore | number \| null | Tidak ditandai | — | Indeks latihan tersimpan; null bila belum ada hasil. |
| questionCount | integer (int32) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |
| durationSeconds | integer (int32) | Tidak ditandai | — | Durasi konfigurasi dalam detik. |
| processing | Processing | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "tryoutId": "00000000-0000-4000-8000-000000000002",
  "title": "Tryout UTBK Contoh",
  "category": "UTBK",
  "mode": "TRYOUT",
  "status": "COMPLETED",
  "terminalReason": "SUBMITTED",
  "topicId": null,
  "topicName": null,
  "startedAt": "2026-11-21T06:50:00Z",
  "finalizedAt": "2026-11-21T07:00:00Z",
  "totalScore": 80,
  "questionCount": 3,
  "durationSeconds": 5400,
  "processing": {
    "state": "READY",
    "poll": false,
    "retryAfterSeconds": 0,
    "errorCode": null
  }
}
```

<a id="historypage"></a>
## HistoryPage

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<HistoryEntry> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |
| summary | HistorySummary | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "items": [
    {
      "attemptId": "00000000-0000-4000-8000-000000000006",
      "tryoutId": "00000000-0000-4000-8000-000000000002",
      "title": "Tryout UTBK Contoh",
      "category": "UTBK",
      "mode": "TRYOUT",
      "status": "COMPLETED",
      "terminalReason": "SUBMITTED",
      "topicId": null,
      "topicName": null,
      "startedAt": "2026-11-21T06:50:00Z",
      "finalizedAt": "2026-11-21T07:00:00Z",
      "totalScore": 80,
      "questionCount": 3,
      "durationSeconds": 5400,
      "processing": {
        "state": "READY",
        "poll": false,
        "retryAfterSeconds": 0,
        "errorCode": null
      }
    }
  ],
  "total": 10,
  "offset": 0,
  "limit": 6,
  "summary": {
    "total": 10,
    "completed": 8,
    "inProgress": 1,
    "scoring": 1,
    "scoringFailed": 0
  }
}
```

<a id="historysummary"></a>
## HistorySummary

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| completed | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| inProgress | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| scoring | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| scoringFailed | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "total": 10,
  "completed": 8,
  "inProgress": 1,
  "scoring": 1,
  "scoringFailed": 0
}
```

<a id="importmetadata"></a>
## ImportMetadata

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| subtestId | string (uuid) | Ya | — | UUID subtes dalam lingkup exam type. |
| topicId | string \| null (uuid) | Tidak ditandai | — | ID topik; harus sesuai subtes. |
| sourceTitle | string | Ya | minLength=0; maxLength=180 | Nama sumber/provenance, maksimal 180 karakter input. |
| sourceYear | integer \| null (int32) | Tidak ditandai | minimum=1900; maximum=2200 | Tahun sumber 1900–2200 atau null. |
| usageScope | string | Tidak ditandai | pattern=PRACTICE\|TRYOUT\|BOTH | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceTitle": "Contoh PDF PastiSiap",
  "sourceYear": 2026,
  "usageScope": "PRACTICE"
}
```

<a id="importresponse"></a>
## ImportResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | UUID batch impor. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| fileId | string (uuid) | Tidak ditandai | — | UUID metadata stored_file sumber. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| topicId | string \| null (uuid) | Tidak ditandai | — | ID topik; harus sesuai subtes. |
| sourceTitle | string | Tidak ditandai | — | Nama sumber/provenance, maksimal 180 karakter input. |
| sourceYear | integer \| null (int32) | Tidak ditandai | — | Tahun sumber 1900–2200 atau null. |
| pageCount | integer \| null (int32) | Tidak ditandai | — | Jumlah halaman setelah worker memproses; awal null. |
| candidateCount | integer (int32) | Tidak ditandai | — | Total kandidat. |
| validCount | integer (int32) | Tidak ditandai | — | Kandidat tanpa validationErrors. |
| invalidCount | integer (int32) | Tidak ditandai | — | Kandidat yang masih mempunyai error. |
| errorCode | string \| null | Tidak ditandai | — | Kode error batch atau null. |
| jobStatus | string \| null | Tidak ditandai | — | Status pekerjaan terpisah dari status batch. |
| jobErrorCode | string \| null | Tidak ditandai | — | Kelas/error terakhir job yang tersensor atau null. |
| createdAt | string (date-time) | Tidak ditandai | — | Timestamp pembuatan record. |

```json
{
  "id": "00000000-0000-4000-8000-000000000020",
  "status": "READY",
  "fileId": "00000000-0000-4000-8000-000000000021",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceTitle": "Contoh PDF PastiSiap",
  "sourceYear": 2026,
  "pageCount": 1,
  "candidateCount": 2,
  "validCount": 2,
  "invalidCount": 0,
  "errorCode": null,
  "jobStatus": "SUCCEEDED",
  "jobErrorCode": null,
  "createdAt": "2026-11-19T07:00:00Z"
}
```

<a id="importsummary"></a>
## ImportSummary

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| batch | ImportResponse | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| originalName | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| uploaderId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "batch": {
    "id": "00000000-0000-4000-8000-000000000020",
    "status": "READY",
    "fileId": "00000000-0000-4000-8000-000000000021",
    "subtestId": "00000000-0000-4000-8000-000000000004",
    "topicId": "00000000-0000-4000-8000-000000000005",
    "sourceTitle": "Contoh PDF PastiSiap",
    "sourceYear": 2026,
    "pageCount": 1,
    "candidateCount": 2,
    "validCount": 2,
    "invalidCount": 0,
    "errorCode": null,
    "jobStatus": "SUCCEEDED",
    "jobErrorCode": null,
    "createdAt": "2026-11-19T07:00:00Z"
  },
  "originalName": "soal-contoh.pdf",
  "uploaderId": "00000000-0000-4000-8000-000000000090"
}
```

<a id="integrityeventrequest"></a>
## IntegrityEventRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| eventId | string (uuid) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| type | string | Ya | pattern=TAB_HIDDEN\|FULLSCREEN_EXIT | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| occurredAt | string (date-time) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "eventId": "00000000-0000-4000-8000-000000000150",
  "type": "TAB_HIDDEN",
  "occurredAt": "2026-12-28T07:00:00Z"
}
```

<a id="integrityeventresponse"></a>
## IntegrityEventResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| attemptId | string (uuid) | Tidak ditandai | — | UUID sesi milik akun aktif. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| terminalReason | string \| null | Tidak ditandai | — | null, SUBMITTED, ABANDONED atau TIMED_OUT. |
| violationCount | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| maximumViolations | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| autoFinalized | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "status": "IN_PROGRESS",
  "terminalReason": null,
  "violationCount": 1,
  "maximumViolations": 3,
  "autoFinalized": false
}
```

<a id="integritypolicy"></a>
## IntegrityPolicy

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| violationCount | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| maximumViolations | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "violationCount": 0,
  "maximumViolations": 3
}
```

<a id="internaluserrequest"></a>
## InternalUserRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| email | string (email) | Ya | minLength=0; maxLength=320 | Alamat email akun; bukan provider subject. |
| displayName | string | Ya | minLength=0; maxLength=120 | Nama tampil pengguna. |
| roles | array<string> | Ya | minItems=0; maxItems=2 | Daftar role aplikasi, misalnya CUSTOMER. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "email": "petugas-baru@example.com",
  "displayName": "Petugas Contoh",
  "roles": [
    "QUESTION_STAFF"
  ],
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

<a id="jobresponse"></a>
## JobResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| type | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| attempts | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| maxAttempts | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| runAfter | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| leaseUntil | string \| null (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| errorCode | string \| null | Tidak ditandai | — | Kode error batch atau null. |
| createdAt | string (date-time) | Tidak ditandai | — | Timestamp pembuatan record. |

```json
{
  "id": "00000000-0000-4000-8000-000000000082",
  "type": "IMPORT_PDF",
  "status": "FAILED",
  "attempts": 5,
  "maxAttempts": 5,
  "runAfter": "2026-11-20T07:00:00Z",
  "leaseUntil": null,
  "errorCode": "EXTRACTION_FAILED",
  "createdAt": "2026-11-20T07:00:00Z"
}
```

<a id="jsonnode"></a>
## JsonNode

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|

```json
{}
```

<a id="keyrefreshreport"></a>
## KeyRefreshReport

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| batchId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| updated | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| unchanged | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| skippedSaved | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| skippedEdited | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "batchId": "00000000-0000-4000-8000-000000000101",
  "updated": 50,
  "unchanged": 110,
  "skippedSaved": 0,
  "skippedEdited": 0
}
```

<a id="lastactivity"></a>
## LastActivity

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| occurredAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| type | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| title | string | Tidak ditandai | — | Judul paket/blueprint. |

```json
{
  "occurredAt": "2026-12-28T07:00:00Z",
  "type": "ATTEMPT",
  "title": "Tryout UTBK Contoh"
}
```

<a id="latestscore"></a>
## LatestScore

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| attemptId | string (uuid) | Tidak ditandai | — | UUID sesi milik akun aktif. |
| score | number | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| completedAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "score": 80,
  "completedAt": "2026-12-30T08:15:00Z"
}
```

<a id="leaderboardresponse"></a>
## LeaderboardResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| rank | integer (int32) | Tidak ditandai | — | Peringkat tersimpan. |
| display_name | string | Tidak ditandai | — | Nama tampil snapshot pada entry. |
| total_score | number | Tidak ditandai | — | Skor tersimpan atau null bila belum dinilai. |
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| period_start | string (date-time) | Tidak ditandai | — | Awal periode cohort. |
| period_end | string (date-time) | Tidak ditandai | — | Akhir periode cohort. |

```json
{
  "rank": 1,
  "display_name": "Siswa Contoh",
  "total_score": 80,
  "category": "UTBK",
  "period_start": "2026-11-01T00:00:00Z",
  "period_end": "2026-12-01T00:00:00Z"
}
```

<a id="learningsummary"></a>
## LearningSummary

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| totalAttempts | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| completedAttempts | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| averageScore | number \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| attemptsLastSevenDays | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "totalAttempts": 10,
  "completedAttempts": 8,
  "averageScore": 75,
  "attemptsLastSevenDays": 3
}
```

<a id="linksourcequestion"></a>
## LinkSourceQuestion

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| questionId | string (uuid) | Ya | — | UUID keluarga master setelah kandidat disimpan, selain itu null. |
| sourceItemCode | string | Ya | minLength=1; pattern=[A-Za-z0-9][A-Za-z0-9_.-]{0,79} | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "questionId": "00000000-0000-4000-8000-000000000007",
  "sourceItemCode": "PU_Q001",
  "reason": "Review sumber dan unggahan soal contoh"
}
```

<a id="loginrequest"></a>
## LoginRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| email | string (email) | Ya | minLength=0; maxLength=320 | Alamat email akun; bukan provider subject. |
| password | string | Ya | minLength=0; maxLength=72 | Password input saja; tidak pernah dikembalikan. Contoh bukan kredensial akun nyata. |

```json
{
  "email": "siswa@example.com",
  "password": "PasswordAman123!"
}
```

<a id="membership"></a>
## Membership

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| tier | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| startsAt | string \| null (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| endsAt | string \| null (date-time) | Tidak ditandai | — | End of the membership grant active at request time |
| accessEndsAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| plan | MembershipPlan \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| scheduledRenewals | array<ScheduledRenewal> | Tidak ditandai | — | Paid future grants in the continuous access chain, ordered by start time |
| benefits | Benefits | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| leaderboardPreviewLimit | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| dailyTryoutLimit | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "tier": "PREMIUM",
  "startsAt": "2026-11-01T00:00:00Z",
  "endsAt": "2026-12-01T00:00:00Z",
  "plan": {
    "id": "00000000-0000-4000-8000-000000000060",
    "code": "PREMIUM_MONTH_R1",
    "name": "Premium 1 bulan",
    "months": 1,
    "amountMinor": 39000,
    "currency": "IDR"
  },
  "benefits": {
    "fullLeaderboard": true
  },
  "leaderboardPreviewLimit": 3,
  "dailyTryoutLimit": 2,
  "accessEndsAt": "2026-12-01T00:00:00Z",
  "scheduledRenewals": []
}
```

<a id="membershipplan"></a>
## MembershipPlan

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| name | string | Tidak ditandai | — | Nama section/subtes. |
| months | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| amountMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| currency | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000060",
  "code": "PREMIUM_MONTH_R1",
  "name": "Premium 1 bulan",
  "months": 1,
  "amountMinor": 39000,
  "currency": "IDR"
}
```

<a id="midtransnotification"></a>
## MidtransNotification

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| order_id | string | Ya | minLength=1; pattern=[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[1-5][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12} | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| transaction_id | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| transaction_status | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status_code | string | Ya | minLength=1; pattern=[1-5][0-9]{2} | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| gross_amount | string | Ya | minLength=1; pattern=[0-9]{1,12}(\.[0-9]{1,2})? | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| signature_key | string | Ya | minLength=1; pattern=[0-9a-fA-F]{128} | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| fraud_status | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "order_id": "00000000-0000-4000-8000-000000000140",
  "transaction_id": "example-transaction-001",
  "transaction_status": "settlement",
  "status_code": "200",
  "gross_amount": "29000.00",
  "signature_key": "00000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000",
  "fraud_status": "accept"
}
```

<a id="money"></a>
## Money

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| currency | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| amountMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| currencyExponent | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "currency": "IDR",
  "amountMinor": 156000,
  "currencyExponent": 0
}
```

<a id="mutationreason"></a>
## MutationReason

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

<a id="navigation"></a>
## Navigation

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| position | integer (int32) | Tidak ditandai | — | Nomor urutan mulai dari 1. |
| answered | boolean | Tidak ditandai | — | Apakah selectedOptionId terisi. |
| flagged | boolean | Tidak ditandai | — | Penanda ragu; default false pada save jika dihilangkan/null. |
| revision | integer (int32) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |

```json
{
  "position": 1,
  "answered": false,
  "flagged": false,
  "revision": 0
}
```

<a id="offerplan"></a>
## OfferPlan

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| name | string | Tidak ditandai | — | Nama section/subtes. |
| months | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| amountMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| currency | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000060",
  "name": "Premium 1 bulan",
  "months": 1,
  "amountMinor": 39000,
  "currency": "IDR"
}
```

<a id="optiondraft"></a>
## OptionDraft

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| code | string | Ya | minLength=1; pattern=[A-E] | Kode resource atau kode opsi sesuai konteks. |
| text | string | Tidak ditandai | minLength=0; maxLength=10000 | Teks opsi authoring. |
| correct | boolean | Ya | — | Kunci opsi; tepat satu true saat publish. Wajib dikirim eksplisit. |
| weight | number | Ya | minimum=0; maximum=1000 | Bobot numerik opsi, request 0–1000. |

```json
{
  "code": "A",
  "text": "4",
  "correct": false,
  "weight": 0
}
```

<a id="optionresponse"></a>
## OptionResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| content | JsonNode | Tidak ditandai | — | JSON konten opsi siswa atau QuestionContent authoring sesuai DTO. |
| correct | boolean \| null | Tidak ditandai | — | null sebelum hasil; true/false setelah penilaian. Untuk TKP, true hanya berarti pilihan bernilai 5. |
| score | number \| null | Tidak ditandai | — | Nilai jika pilihan ini dipilih, misalnya 1 sampai 5 pada TKP. null sebelum hasil dan pada sesi yang dinilai benar/salah. |

```json
{
  "id": "00000000-0000-4000-8000-000000000011",
  "code": "A",
  "content": {
    "text": "4"
  },
  "correct": null,
  "score": null
}
```

<a id="ordercurrencysummary"></a>
## OrderCurrencySummary

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| currency | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| totalMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| totalOrders | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| paidOrders | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| pendingOrders | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| currencyExponent | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "currency": "IDR",
  "totalMinor": 39000,
  "totalOrders": 1,
  "paidOrders": 1,
  "pendingOrders": 0,
  "currencyExponent": 0
}
```

<a id="orderdetail"></a>
## OrderDetail

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| order | OrderResponse | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| events | array<PaymentEventResponse> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| refunds | array<RefundResponse> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "order": {
    "id": "00000000-0000-4000-8000-000000000090",
    "userId": "00000000-0000-4000-8000-000000000090",
    "userEmail": "pengguna@example.com",
    "planId": "00000000-0000-4000-8000-000000000090",
    "planCode": "Contoh",
    "months": 1,
    "amountMinor": 1,
    "currency": "IDR",
    "status": "ACTIVE",
    "provider": "EXAMPLE_PROVIDER",
    "providerOrderId": "example-order-001",
    "createdAt": "2026-11-20T07:00:00Z",
    "expiresAt": "2026-11-20T07:00:00Z"
  },
  "events": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "provider": "EXAMPLE_PROVIDER",
      "providerEventId": "example-event-001",
      "amountMinor": 1,
      "verified": true,
      "signatureStatus": "VERIFIED",
      "receivedAt": "2026-11-20T07:00:00Z"
    }
  ],
  "refunds": [
    {
      "id": "00000000-0000-4000-8000-000000000080",
      "orderId": "00000000-0000-4000-8000-000000000081",
      "amountMinor": 10000,
      "currency": "IDR",
      "status": "PENDING_PROVIDER",
      "createdAt": "2026-11-20T07:00:00Z",
      "completedAt": null
    }
  ]
}
```

<a id="orderresponse"></a>
## OrderResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| userId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| userEmail | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| planId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| planCode | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| months | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| amountMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| currency | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| provider | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| providerOrderId | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| createdAt | string (date-time) | Tidak ditandai | — | Timestamp pembuatan record. |
| expiresAt | string \| null (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "userId": "00000000-0000-4000-8000-000000000090",
  "userEmail": "pengguna@example.com",
  "planId": "00000000-0000-4000-8000-000000000090",
  "planCode": "Contoh",
  "months": 1,
  "amountMinor": 1,
  "currency": "IDR",
  "status": "ACTIVE",
  "provider": "EXAMPLE_PROVIDER",
  "providerOrderId": "example-order-001",
  "createdAt": "2026-11-20T07:00:00Z",
  "expiresAt": "2026-11-20T07:00:00Z"
}
```

<a id="pageresponseactionitem"></a>
## PageResponseActionItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<ActionItem> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "itemType": "IMPORT",
      "resourceId": "00000000-0000-4000-8000-000000000101",
      "title": "Sumber UTBK 2025 paket A",
      "actionCode": "CANDIDATE_UNSAVED",
      "status": "READY",
      "createdAt": "2026-11-22T01:00:00Z",
      "updatedAt": "2026-11-22T01:00:00Z"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponseadminsubscriptionresponse"></a>
## PageResponseAdminSubscriptionResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<AdminSubscriptionResponse> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "userId": "00000000-0000-4000-8000-000000000090",
      "startsAt": "2026-11-20T07:00:00Z",
      "endsAt": "2026-11-20T07:00:00Z",
      "status": "ACTIVE",
      "grants": [
        {
          "id": "00000000-0000-4000-8000-000000000090",
          "orderId": "00000000-0000-4000-8000-000000000090",
          "startsAt": "2026-11-20T07:00:00Z",
          "endsAt": "2026-11-20T07:00:00Z",
          "revokedAt": "2026-11-20T07:00:00Z"
        }
      ]
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponseadminuserresponse"></a>
## PageResponseAdminUserResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<AdminUserResponse> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000001",
      "email": "petugas@example.com",
      "displayName": "Petugas Contoh",
      "userType": "INTERNAL",
      "status": "ACTIVE",
      "roles": [
        "QUESTION_STAFF"
      ],
      "createdAt": "2026-11-20T07:00:00Z",
      "updatedAt": "2026-11-20T07:00:00Z"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponseassessmentquestioncandidate"></a>
## PageResponseAssessmentQuestionCandidate

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<AssessmentQuestionCandidate> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "questionId": "00000000-0000-4000-8000-000000000220",
      "questionVersionId": "00000000-0000-4000-8000-000000000200",
      "code": "Q-EXAMPLE",
      "stemText": "Berapa hasil 2 + 3?",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "examType": "SNBT",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtest": "Penalaran Umum",
      "difficulty": "EASY",
      "sourceYear": 2026
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponseauditresponse"></a>
## PageResponseAuditResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<AuditResponse> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "actorId": "00000000-0000-4000-8000-000000000090",
      "action": "USER_STATUS_CHANGED",
      "entityType": "USER",
      "entityId": "00000000-0000-4000-8000-000000000090",
      "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh",
      "requestId": "example-request-id",
      "occurredAt": "2026-11-20T07:00:00Z",
      "before": {},
      "after": {}
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponseblueprintresponse"></a>
## PageResponseBlueprintResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<BlueprintResponse> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000002",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "code": "TRYOUT_UTBK_01",
      "title": "Tryout UTBK 01",
      "status": "ACTIVE",
      "activeVersionId": "00000000-0000-4000-8000-000000000003",
      "packageNumber": 1,
      "editionYear": 2027,
      "description": "Paket latihan UTBK edisi 2027",
      "revision": 0
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponsecohort"></a>
## PageResponseCohort

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<Cohort> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000061",
      "title": "Tryout UTBK Contoh",
      "category": "UTBK",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "formId": "00000000-0000-4000-8000-000000000062",
      "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
      "periodStart": "2026-11-01T00:00:00Z",
      "periodEnd": "2026-12-01T00:00:00Z",
      "attemptPolicy": "BEST",
      "ended": false,
      "cohortType": "WEEKLY_PERFORMANCE",
      "code": "UTBK_2026_11",
      "eventStatus": "OPEN",
      "registrationStart": null,
      "registrationEnd": null,
      "attemptStart": null,
      "attemptEnd": null,
      "publicationAt": null
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponsecontentaudit"></a>
## PageResponseContentAudit

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<ContentAudit> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "actorId": "00000000-0000-4000-8000-000000000090",
      "action": "USER_STATUS_CHANGED",
      "entityId": "00000000-0000-4000-8000-000000000090",
      "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh",
      "requestId": "example-request-id",
      "occurredAt": "2026-11-20T07:00:00Z"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponseimportsummary"></a>
## PageResponseImportSummary

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<ImportSummary> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "batch": {
        "id": "00000000-0000-4000-8000-000000000020",
        "status": "READY",
        "fileId": "00000000-0000-4000-8000-000000000021",
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "topicId": "00000000-0000-4000-8000-000000000005",
        "sourceTitle": "Contoh PDF PastiSiap",
        "sourceYear": 2026,
        "pageCount": 1,
        "candidateCount": 2,
        "validCount": 2,
        "invalidCount": 0,
        "errorCode": null,
        "jobStatus": "SUCCEEDED",
        "jobErrorCode": null,
        "createdAt": "2026-11-19T07:00:00Z"
      },
      "originalName": "soal-contoh.pdf",
      "uploaderId": "00000000-0000-4000-8000-000000000090"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponsejobresponse"></a>
## PageResponseJobResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<JobResponse> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000082",
      "type": "IMPORT_PDF",
      "status": "FAILED",
      "attempts": 5,
      "maxAttempts": 5,
      "runAfter": "2026-11-20T07:00:00Z",
      "leaseUntil": null,
      "errorCode": "EXTRACTION_FAILED",
      "createdAt": "2026-11-20T07:00:00Z"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponseorderresponse"></a>
## PageResponseOrderResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<OrderResponse> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "userId": "00000000-0000-4000-8000-000000000090",
      "userEmail": "pengguna@example.com",
      "planId": "00000000-0000-4000-8000-000000000090",
      "planCode": "Contoh",
      "months": 1,
      "amountMinor": 1,
      "currency": "IDR",
      "status": "ACTIVE",
      "provider": "EXAMPLE_PROVIDER",
      "providerOrderId": "example-order-001",
      "createdAt": "2026-11-20T07:00:00Z",
      "expiresAt": "2026-11-20T07:00:00Z"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponseplan"></a>
## PageResponsePlan

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<Plan> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000060",
      "code": "PREMIUM_MONTH_R1",
      "familyCode": "PREMIUM_MONTH",
      "revision": 1,
      "name": "Premium 1 bulan",
      "months": 1,
      "amountMinor": 39000,
      "currency": "IDR",
      "benefits": {
        "fullLeaderboard": true
      }
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponseplanresponse"></a>
## PageResponsePlanResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<PlanResponse> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "code": "EXAMPLE",
      "familyCode": "PREMIUM_1_MONTH",
      "revision": 1,
      "name": "Nama contoh",
      "months": 1,
      "amountMinor": 1,
      "currency": "IDR",
      "benefits": {
        "fullLeaderboard": true
      },
      "active": true
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponsepolicyresponse"></a>
## PageResponsePolicyResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<PolicyResponse> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000070",
      "code": "BINARY_100",
      "version": 1,
      "method": "BINARY",
      "scale": 100,
      "rules": {
        "correctPoints": 1,
        "wrongPoints": 0,
        "emptyPoints": 0
      },
      "status": "ACTIVE",
      "deletable": false,
      "usage": {
        "blueprintVersions": 1,
        "assessmentVersions": 0,
        "scoreRuns": 0,
        "leaderboardCohorts": 0,
        "total": 1
      }
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponsepoolrequirement"></a>
## PageResponsePoolRequirement

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<PoolRequirement> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "blueprintId": "00000000-0000-4000-8000-000000000090",
      "blueprintTitle": "Tryout contoh",
      "versionId": "00000000-0000-4000-8000-000000000090",
      "version": 1,
      "position": 1,
      "subtestId": "00000000-0000-4000-8000-000000000090",
      "subtestName": "Penalaran Numerik",
      "required": 1,
      "publishedAvailable": 1
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponsequestionsource"></a>
## PageResponseQuestionSource

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<QuestionSource> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000100",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "code": "UTBK_2025_A",
      "sourceYear": 2025,
      "title": "Sumber UTBK 2025 paket A",
      "status": "ACTIVE",
      "questionCount": 100,
      "publishedCount": 80,
      "usageScope": "BOTH",
      "revision": 0,
      "publishedToStudents": false,
      "practiceQuestionCount": 40
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponsequestionsummary"></a>
## PageResponseQuestionSummary

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<QuestionSummary> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000007",
      "code": "Q-EXAMPLE",
      "versionId": "00000000-0000-4000-8000-000000000008",
      "version": 1,
      "status": "DRAFT",
      "revision": 0,
      "category": "UTBK",
      "examType": "TPS",
      "subtest": "Penalaran Numerik",
      "topic": "Aritmetika",
      "sourceYear": 2026,
      "sourceTitle": "Sumber contoh",
      "stemPreview": "Berapa hasil satu tambah satu?",
      "batchId": null
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponsereleaseitem"></a>
## PageResponseReleaseItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<ReleaseItem> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "position": 1,
      "questionId": "00000000-0000-4000-8000-000000000007",
      "questionVersionId": "00000000-0000-4000-8000-000000000008",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "topicId": null,
      "sourceItemCode": "PU-001",
      "difficulty": "EASY",
      "answerType": "SINGLE_CHOICE"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponsereleasesummary"></a>
## PageResponseReleaseSummary

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<ReleaseSummary> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000130",
      "questionSetId": "00000000-0000-4000-8000-000000000100",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "sourceCode": "CPNS_2027_PAKET_A",
      "sourceTitle": "CPNS Paket A",
      "sourceYear": 2027,
      "releaseNumber": 1,
      "status": "SUBMITTED",
      "usageScope": "BOTH",
      "revision": 1,
      "requestedCount": 110,
      "itemCount": 110,
      "excludedCount": 0,
      "createdBy": "00000000-0000-4000-8000-000000000001",
      "submittedBy": "00000000-0000-4000-8000-000000000001",
      "approvedBy": null,
      "rejectedBy": null,
      "supersededBy": null,
      "decisionReason": null,
      "createdAt": "2026-12-28T07:00:00Z",
      "submittedAt": "2026-12-28T07:00:00Z",
      "approvedAt": null,
      "rejectedAt": null,
      "updatedAt": "2026-12-28T07:00:00Z"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponsesourcecard"></a>
## PageResponseSourceCard

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<SourceCard> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000026",
      "title": "Sumber UTBK 2025 Paket A",
      "sourceYear": 2025,
      "category": "UTBK",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "examType": "SNBT",
      "usageScope": "BOTH",
      "questionCount": 120
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 12
}
```

<a id="pageresponsesourceitem"></a>
## PageResponseSourceItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<SourceItem> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "questionId": "00000000-0000-4000-8000-000000000007",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "sourceItemCode": "PU_Q001",
      "latestVersionId": "00000000-0000-4000-8000-000000000008",
      "status": "PUBLISHED",
      "difficulty": "MEDIUM",
      "archived": false
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponsetopiccard"></a>
## PageResponseTopicCard

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<TopicCard> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000005",
      "topic": "Aritmetika",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestCode": "NUMERIK",
      "subtest": "Penalaran Numerik",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "examType": "TPS",
      "category": "UTBK",
      "questionCount": 12,
      "ready": true
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponseuploadhistoryitem"></a>
## PageResponseUploadHistoryItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<UploadHistoryItem> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000020",
      "inputFormat": "XLSM",
      "originalName": "SNBT_TO9.xlsm",
      "sourceTitle": "SNBT TO9",
      "createdAt": "2026-11-22T01:00:00Z",
      "uploader": {
        "id": "00000000-0000-4000-8000-000000000001",
        "displayName": "Tim Konten"
      },
      "status": "READY",
      "jobStatus": "SUCCEEDED",
      "candidateCount": 160,
      "validCount": 116,
      "invalidCount": 44,
      "savedQuestionCount": 12,
      "revision": 3,
      "deletedAt": null,
      "permissions": {
        "canDelete": true,
        "deleteBlockedReason": null,
        "canRestore": false,
        "restoreBlockedReason": "NOT_IN_TRASH"
      },
      "invalidUnsavedCount": 44,
      "validUnsavedCount": 104,
      "draftCount": 2,
      "publishedCount": 10,
      "poolEligibleCount": 10,
      "snapshotToken": "example-snapshot-token"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponseuseranalysisitem"></a>
## PageResponseUserAnalysisItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<UserAnalysisItem> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000001",
      "email": "siswa@example.com",
      "displayName": "Nama Siswa",
      "userType": "SISWA",
      "status": "ACTIVE",
      "roles": [
        "CUSTOMER"
      ],
      "emailVerifiedAt": null,
      "createdAt": "2026-12-01T00:00:00Z",
      "updatedAt": "2026-12-28T07:00:00Z",
      "activeSubscription": {
        "status": "ACTIVE",
        "planCode": "PREMIUM_MONTH_R1",
        "planName": "Premium 1 bulan",
        "startsAt": "2026-12-01T00:00:00Z",
        "endsAt": "2027-01-01T00:00:00Z"
      },
      "learning": {
        "totalAttempts": 10,
        "completedAttempts": 8,
        "averageScore": 75,
        "attemptsLastSevenDays": 3
      },
      "lastActivity": {
        "occurredAt": "2026-12-28T07:00:00Z",
        "type": "ATTEMPT",
        "title": "Tryout UTBK Contoh"
      },
      "orders": [
        {
          "currency": "IDR",
          "totalMinor": 39000,
          "totalOrders": 1,
          "paidOrders": 1,
          "pendingOrders": 0,
          "currencyExponent": 0
        }
      ]
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponseuserattempt"></a>
## PageResponseUserAttempt

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<UserAttempt> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "title": "Tryout contoh",
      "mode": "TRYOUT",
      "status": "ACTIVE",
      "terminalReason": "SUBMITTED",
      "startedAt": "2026-11-20T07:00:00Z",
      "finalizedAt": "2026-11-20T07:00:00Z",
      "score": 1
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponsevisitoreventitem"></a>
## PageResponseVisitorEventItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<VisitorEventItem> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000165",
      "visitorId": "0123456789abcdef",
      "occurredAt": "2026-12-28T07:00:00Z",
      "source": "instagram",
      "type": "ACCESS",
      "path": "/paket"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponsevoucherresponse"></a>
## PageResponseVoucherResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<VoucherResponse> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000141",
      "code": "HEMAT10",
      "planId": "00000000-0000-4000-8000-000000000060",
      "discountMinor": 10000,
      "startsAt": "2026-12-28T07:00:00Z",
      "endsAt": "2027-01-31T16:59:59Z",
      "totalQuota": 100,
      "perAccountLimit": 1,
      "active": true,
      "archivedAt": null,
      "reserved": 1,
      "used": 4,
      "available": 95,
      "showToStudents": true,
      "showBanner": true,
      "showPopup": true,
      "repeatAfterDays": 3
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="pageresponseworkbookimport"></a>
## PageResponseWorkbookImport

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<WorkbookImport> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000101",
      "questionSetId": "00000000-0000-4000-8000-000000000100",
      "fileId": "00000000-0000-4000-8000-000000000021",
      "inputFormat": "XLSX",
      "status": "READY",
      "candidateCount": 2,
      "validCount": 2,
      "invalidCount": 0,
      "errorCode": null,
      "jobStatus": "SUCCEEDED",
      "createdAt": "2026-11-21T07:00:00Z",
      "sheets": [
        {
          "id": "00000000-0000-4000-8000-000000000102",
          "sheetName": "NUMERIK",
          "subtestId": "00000000-0000-4000-8000-000000000004",
          "sheetIndex": 0,
          "status": "READY",
          "candidateCount": 2,
          "invalidCount": 0
        }
      ],
      "templateVersionId": "00000000-0000-4000-8000-000000000120",
      "errorDetail": null,
      "submittedReleaseId": null,
      "originalName": "soal-utbk.xlsx",
      "uploader": {
        "id": "00000000-0000-4000-8000-000000000001",
        "displayName": "Tim Konten"
      }
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 20
}
```

<a id="passageresponse"></a>
## PassageResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| title | string \| null | Tidak ditandai | — | Judul paket/blueprint. |
| text | string | Tidak ditandai | — | Teks opsi authoring. |

```json
{
  "title": null,
  "text": "Contoh bacaan yang tampil di samping pertanyaan."
}
```

<a id="paymenteventresponse"></a>
## PaymentEventResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| provider | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| providerEventId | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| amountMinor | integer \| null (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| verified | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| signatureStatus | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| receivedAt | string (date-time) | Tidak ditandai | — | Waktu server menerima save. |

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "provider": "EXAMPLE_PROVIDER",
  "providerEventId": "example-event-001",
  "amountMinor": 1,
  "verified": true,
  "signatureStatus": "VERIFIED",
  "receivedAt": "2026-11-20T07:00:00Z"
}
```

<a id="paymentinstruction"></a>
## PaymentInstruction

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| title | string | Tidak ditandai | — | Judul paket/blueprint. |
| steps | array<string> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "title": "Contoh judul",
  "steps": [
    "Contoh langkah"
  ]
}
```

<a id="paymentmethoditem"></a>
## PaymentMethodItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| code | string | Tidak ditandai | enum=QRIS/BCA_VA/BNI_VA/BRI_VA/MANDIRI_BILL/GOPAY/SHOPEEPAY/CREDIT_CARD | Kode resource atau kode opsi sesuai konteks. |
| displayName | string | Tidak ditandai | — | Nama tampil pengguna. |
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| enabled | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| paymentFlow | string | Tidak ditandai | enum=SNAP_REDIRECT/CORE_API | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "code": "QRIS",
  "displayName": "QRIS",
  "category": "QR_CODE",
  "enabled": true,
  "paymentFlow": "CORE_API"
}
```

<a id="paymentmethodsresponse"></a>
## PaymentMethodsResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| selectionEnabled | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| items | array<PaymentMethodItem> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "selectionEnabled": true,
  "items": [
    {
      "code": "QRIS",
      "displayName": "QRIS",
      "category": "QR_CODE",
      "enabled": true,
      "paymentFlow": "CORE_API"
    }
  ]
}
```

<a id="paymentpresentation"></a>
## PaymentPresentation

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|

```json
{}
```

<a id="paymentstatus"></a>
## PaymentStatus

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| provider | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| providerReference | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| amountMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| currency | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| updatedAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| accessGrant | AccessGrant \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000140",
  "status": "PAID",
  "provider": "MIDTRANS",
  "providerReference": "00000000-0000-4000-8000-000000000140",
  "amountMinor": 29000,
  "currency": "IDR",
  "updatedAt": "2026-12-28T07:00:00Z",
  "accessGrant": {
    "startsAt": "2026-12-28T07:00:00Z",
    "endsAt": "2027-01-28T07:00:00Z"
  }
}
```

<a id="plan"></a>
## Plan

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| familyCode | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| revision | integer (int32) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |
| name | string | Tidak ditandai | — | Nama section/subtes. |
| months | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| amountMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| currency | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| benefits | Benefits | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000060",
  "code": "PREMIUM_MONTH_R1",
  "familyCode": "PREMIUM_MONTH",
  "revision": 1,
  "name": "Premium 1 bulan",
  "months": 1,
  "amountMinor": 39000,
  "currency": "IDR",
  "benefits": {
    "fullLeaderboard": true
  }
}
```

<a id="planbenefits"></a>
## PlanBenefits

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| fullLeaderboard | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "fullLeaderboard": true
}
```

<a id="planrequest"></a>
## PlanRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| code | string | Ya | minLength=1; pattern=[A-Z][A-Z0-9_]{1,59} | Kode resource atau kode opsi sesuai konteks. |
| name | string | Ya | minLength=0; maxLength=120 | Nama section/subtes. |
| months | integer (int32) | Tidak ditandai | minimum=1; maximum=36 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| amountMinor | integer (int64) | Tidak ditandai | minimum=0; maximum=1000000000000 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| currency | string | Ya | minLength=1; pattern=[A-Z]{3} | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| benefits | PlanBenefits | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "code": "PREMIUM_1_MONTH",
  "name": "Premium 1 bulan",
  "months": 1,
  "amountMinor": 39000,
  "currency": "IDR",
  "benefits": {
    "fullLeaderboard": true
  },
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

<a id="planresponse"></a>
## PlanResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| familyCode | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| revision | integer (int32) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |
| name | string | Tidak ditandai | — | Nama section/subtes. |
| months | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| amountMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| currency | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| benefits | PlanBenefits | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| active | boolean | Tidak ditandai | — | Hak/grant masih berlaku saat server membaca. |

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "code": "EXAMPLE",
  "familyCode": "PREMIUM_1_MONTH",
  "revision": 1,
  "name": "Nama contoh",
  "months": 1,
  "amountMinor": 1,
  "currency": "IDR",
  "benefits": {
    "fullLeaderboard": true
  },
  "active": true
}
```

<a id="pointsaccount"></a>
## PointsAccount

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| balance | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| updatedAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| recentEntries | array<PointsEntry> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "balance": 125,
  "updatedAt": "2026-12-28T07:00:00Z",
  "recentEntries": [
    {
      "id": "00000000-0000-4000-8000-000000000160",
      "eventType": "TRYOUT_COMPLETED",
      "sourceId": "00000000-0000-4000-8000-000000000006",
      "delta": 25,
      "occurredAt": "2026-12-28T07:00:00Z"
    }
  ]
}
```

<a id="pointsadjustmentrequest"></a>
## PointsAdjustmentRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| userId | string (uuid) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| delta | integer (int32) | Tidak ditandai | minimum=-1000000; maximum=1000000 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "userId": "00000000-0000-4000-8000-000000000001",
  "delta": 25,
  "reason": "Pemeriksaan operasional berdasarkan tiket contoh"
}
```

<a id="pointsentry"></a>
## PointsEntry

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| eventType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sourceId | string (uuid) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| delta | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| occurredAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000160",
  "eventType": "TRYOUT_COMPLETED",
  "sourceId": "00000000-0000-4000-8000-000000000006",
  "delta": 25,
  "occurredAt": "2026-12-28T07:00:00Z"
}
```

<a id="pointssummary"></a>
## PointsSummary

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| balance | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| updatedAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "balance": 125,
  "updatedAt": "2026-12-28T07:00:00Z"
}
```

<a id="policydeleterequest"></a>
## PolicyDeleteRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| reason | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "reason": "Pemeriksaan operasional berdasarkan tiket contoh"
}
```

<a id="policyrequest"></a>
## PolicyRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| code | string | Ya | minLength=1; pattern=[A-Z][A-Z0-9_]{1,79} | Kode resource atau kode opsi sesuai konteks. |
| method | string | Ya | minLength=1; pattern=BINARY\|OPTION_WEIGHT | Metode scoring BINARY atau OPTION_WEIGHT setelah hasil tersedia. |
| scale | number | Ya | minimum=0.0001; maximum=1000000 | Skala normalisasi indeks latihan. |
| rules | ScoreRules | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "code": "BINARY_100",
  "method": "BINARY",
  "scale": 100,
  "rules": {
    "correctPoints": 1,
    "wrongPoints": 0,
    "emptyPoints": 0
  },
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

<a id="policyresponse"></a>
## PolicyResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| version | integer (int32) | Tidak ditandai | — | Nomor versi positif. |
| method | string | Tidak ditandai | — | Metode scoring BINARY atau OPTION_WEIGHT setelah hasil tersedia. |
| scale | number | Tidak ditandai | — | Skala normalisasi indeks latihan. |
| rules | ScoreRules | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| deletable | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| usage | PolicyUsage | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000070",
  "code": "BINARY_100",
  "version": 1,
  "method": "BINARY",
  "scale": 100,
  "rules": {
    "correctPoints": 1,
    "wrongPoints": 0,
    "emptyPoints": 0
  },
  "status": "ACTIVE",
  "deletable": false,
  "usage": {
    "blueprintVersions": 1,
    "assessmentVersions": 0,
    "scoreRuns": 0,
    "leaderboardCohorts": 0,
    "total": 1
  }
}
```

<a id="policyusage"></a>
## PolicyUsage

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| blueprintVersions | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| assessmentVersions | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| scoreRuns | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| leaderboardCohorts | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "blueprintVersions": 1,
  "assessmentVersions": 0,
  "scoreRuns": 0,
  "leaderboardCohorts": 0,
  "total": 1
}
```

<a id="poolrequirement"></a>
## PoolRequirement

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| blueprintId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| blueprintTitle | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| versionId | string (uuid) | Tidak ditandai | — | UUID versi soal terbaru yang dikembalikan. |
| version | integer (int32) | Tidak ditandai | — | Nomor versi positif. |
| position | integer (int32) | Tidak ditandai | — | Nomor urutan mulai dari 1. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| subtestName | string | Tidak ditandai | — | Nama subtes. |
| required | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| publishedAvailable | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "blueprintId": "00000000-0000-4000-8000-000000000090",
  "blueprintTitle": "Tryout contoh",
  "versionId": "00000000-0000-4000-8000-000000000090",
  "version": 1,
  "position": 1,
  "subtestId": "00000000-0000-4000-8000-000000000090",
  "subtestName": "Penalaran Numerik",
  "required": 1,
  "publishedAvailable": 1
}
```

<a id="practicecategoriesresponse"></a>
## PracticeCategoriesResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<PracticeCategory> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "items": [
    {
      "category": "UTBK",
      "maxQuestionCount": 40,
      "secondsPerQuestion": 120,
      "questionCount": 120,
      "subtests": [
        {
          "subtestId": "00000000-0000-4000-8000-000000000004",
          "name": "Penalaran Umum",
          "examTypeId": "00000000-0000-4000-8000-000000000025",
          "examType": "SNBT",
          "questionCount": 120,
          "maxQuestionCount": 50
        }
      ],
      "latestScore": {
        "attemptId": "00000000-0000-4000-8000-000000000006",
        "score": 80,
        "completedAt": "2026-12-30T08:15:00Z"
      }
    }
  ]
}
```

<a id="practicecategory"></a>
## PracticeCategory

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| maxQuestionCount | integer (int32) | Tidak ditandai | — | Batas jumlah latihan min(stok,50); 0 bila belum ada stok. |
| secondsPerQuestion | integer (int32) | Tidak ditandai | — | Durasi teknis per soal dalam detik; saat ini 120. |
| questionCount | integer (int32) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |
| subtests | array<PracticeSubtest> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| latestScore | LatestScore \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "category": "UTBK",
  "maxQuestionCount": 40,
  "secondsPerQuestion": 120,
  "questionCount": 120,
  "subtests": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "name": "Penalaran Umum",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "examType": "SNBT",
      "questionCount": 120,
      "maxQuestionCount": 50
    }
  ],
  "latestScore": {
    "attemptId": "00000000-0000-4000-8000-000000000006",
    "score": 80,
    "completedAt": "2026-12-30T08:15:00Z"
  }
}
```

<a id="practicelimit"></a>
## PracticeLimit

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| examType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| maxQuestionCount | integer (int32) | Tidak ditandai | — | Batas jumlah latihan min(stok,50); 0 bila belum ada stok. |

```json
{
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "category": "UTBK",
  "examType": "SNBT",
  "maxQuestionCount": 40
}
```

<a id="practicelimitrequest"></a>
## PracticeLimitRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| maxQuestionCount | integer (int32) | Ya | minimum=10; maximum=50 | Batas jumlah latihan min(stok,50); 0 bila belum ada stok. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "maxQuestionCount": 40,
  "reason": "Menyesuaikan panjang sesi latihan"
}
```

<a id="practicelimitsresponse"></a>
## PracticeLimitsResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<PracticeLimit> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "items": [
    {
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "category": "UTBK",
      "examType": "SNBT",
      "maxQuestionCount": 40
    }
  ]
}
```

<a id="practicesection"></a>
## PracticeSection

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| name | string | Tidak ditandai | — | Nama section/subtes. |
| availableCount | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| questionCount | integer (int32) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |

```json
{
  "subtestId": "00000000-0000-4000-8000-000000000003",
  "code": "TWK",
  "name": "Tes Wawasan Kebangsaan",
  "availableCount": 100,
  "questionCount": 15
}
```

<a id="practicesectionrequest"></a>
## PracticeSectionRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| subtestId | string (uuid) | Ya | — | UUID subtes dalam lingkup exam type. |
| questionCount | integer (int32) | Ya | minimum=0; maximum=50 | Jumlah soal diminta pada practice atau kebutuhan section. |

```json
{
  "subtestId": "00000000-0000-4000-8000-000000000003",
  "questionCount": 15
}
```

<a id="practicesubtest"></a>
## PracticeSubtest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| name | string | Tidak ditandai | — | Nama section/subtes. |
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| examType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| questionCount | integer (int32) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |
| maxQuestionCount | integer (int32) | Tidak ditandai | — | Batas jumlah latihan min(stok,50); 0 bila belum ada stok. |

```json
{
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "name": "Penalaran Umum",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "examType": "SNBT",
  "questionCount": 120,
  "maxQuestionCount": 50
}
```

<a id="practicetopicdetail"></a>
## PracticeTopicDetail

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| topic | string | Tidak ditandai | — | Nama topik. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| subtestCode | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| subtest | string | Tidak ditandai | — | Nama subtes. |
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| examType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| questionCount | integer (int64) | Tidak ditandai | — | Stok soal PUBLISHED yang tidak diarsipkan pada topik aktif. |
| defaultQuestionCount | integer (int32) | Tidak ditandai | — | Jumlah latihan default min(stok,10). |
| maxQuestionCount | integer (int32) | Tidak ditandai | — | Batas jumlah latihan min(stok,50); 0 bila belum ada stok. |
| secondsPerQuestion | integer (int32) | Tidak ditandai | — | Durasi teknis per soal dalam detik; saat ini 120. |
| ready | boolean | Tidak ditandai | — | Seluruh section mempunyai stok global minimal kebutuhan. |

```json
{
  "id": "00000000-0000-4000-8000-000000000005",
  "topic": "Aritmetika Dasar Contoh",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "subtestCode": "NUMERIK",
  "subtest": "Penalaran Numerik Contoh",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "examType": "Tes Numerik Contoh",
  "category": "UTBK",
  "questionCount": 12,
  "defaultQuestionCount": 10,
  "maxQuestionCount": 12,
  "secondsPerQuestion": 120,
  "ready": true
}
```

<a id="practicetopicresponse"></a>
## PracticeTopicResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | UUID topic untuk StartPracticeRequest.topicId. |
| topic | string | Tidak ditandai | — | Nama topik. |
| subtest_code | string | Tidak ditandai | — | Kode subtes. |
| subtest | string | Tidak ditandai | — | Nama subtes. |
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| question_count | integer (int64) | Tidak ditandai | — | Jumlah soal per paket/topik. |

```json
{
  "id": "00000000-0000-4000-8000-000000000005",
  "topic": "Aritmetika Dasar Contoh",
  "subtest_code": "NUMERIK",
  "subtest": "Penalaran Numerik Contoh",
  "category": "UTBK",
  "question_count": 12
}
```

<a id="previewrequest"></a>
## PreviewRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| durationSeconds | integer (int32) | Tidak ditandai | minimum=60; maximum=86400 | Durasi konfigurasi dalam detik. |
| scoringPolicyId | string (uuid) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sections | array<SectionRequest> | Ya | minItems=0; maxItems=30 | Rincian subtes atau section pada konteks DTO. |

```json
{
  "durationSeconds": 600,
  "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
  "sections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "questionCount": 2,
      "questionSetIds": [
        "00000000-0000-4000-8000-000000000026"
      ],
      "difficultyQuotas": [],
      "repeatPolicy": "RECYCLE_OLDEST",
      "topicId": null,
      "sourceYear": null
    }
  ]
}
```

<a id="privacyrequest"></a>
## PrivacyRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| leaderboardOptIn | boolean | Ya | — | Persetujuan tampil pada leaderboard; diubah lewat PATCH privacy, bukan PATCH profile. |

```json
{
  "leaderboardOptIn": true
}
```

<a id="privacyresponse"></a>
## PrivacyResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| leaderboardOptIn | boolean | Tidak ditandai | — | Persetujuan tampil pada leaderboard; diubah lewat PATCH privacy, bukan PATCH profile. |
| updatedAt | string \| null (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "leaderboardOptIn": true,
  "updatedAt": "2026-11-21T07:00:00Z"
}
```

<a id="processing"></a>
## Processing

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| state | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| poll | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| retryAfterSeconds | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| errorCode | string \| null | Tidak ditandai | — | Kode error batch atau null. |

```json
{
  "state": "READY",
  "poll": false,
  "retryAfterSeconds": 0,
  "errorCode": null
}
```

<a id="publicationrequest"></a>
## PublicationRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| expectedPublishedVersionId | string (uuid) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| expectedRevision | integer (int64) | Ya | minimum=0 | Revision yang terakhir diketahui client; >=0. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "expectedPublishedVersionId": "00000000-0000-4000-8000-000000000008",
  "expectedRevision": 1,
  "reason": "Tarik soal untuk review kunci jawaban"
}
```

<a id="publicationstate"></a>
## PublicationState

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| questionId | string (uuid) | Tidak ditandai | — | UUID keluarga master setelah kandidat disimpan, selain itu null. |
| publishedVersionId | string (uuid) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| publicationStatus | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| revision | integer (int64) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |
| usageScope | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| affectedBlueprintCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "questionId": "00000000-0000-4000-8000-000000000007",
  "publishedVersionId": "00000000-0000-4000-8000-000000000008",
  "publicationStatus": "UNPUBLISHED",
  "revision": 2,
  "usageScope": "TRYOUT",
  "affectedBlueprintCount": 1
}
```

<a id="publishoptions"></a>
## PublishOptions

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| expectedVersionId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| expectedRevision | integer (int64) | Tidak ditandai | minimum=0 | Revision yang terakhir diketahui client; >=0. |
| reason | string | Tidak ditandai | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "expectedVersionId": "00000000-0000-4000-8000-000000000008",
  "expectedRevision": 0,
  "reason": "Isi dan kunci sudah diperiksa"
}
```

<a id="publishrequest"></a>
## PublishRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| expectedActiveVersionId | string \| null (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "expectedActiveVersionId": null,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

<a id="publishreviewedrequest"></a>
## PublishReviewedRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| expectedVersionId | string (uuid) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| expectedRevision | integer (int64) | Ya | minimum=0 | Revision yang terakhir diketahui client; >=0. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "expectedVersionId": "00000000-0000-4000-8000-000000000008",
  "expectedRevision": 2,
  "reason": "Isi, kunci dan pembahasan telah diperiksa"
}
```

<a id="qrcodepresentation"></a>
## QrCodePresentation

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|

```json
{
  "type": "QR_CODE",
  "imageUrl": "/api/v1/checkout-sessions/00000000-0000-4000-8000-000000000140/qr",
  "downloadUrl": "/api/v1/checkout-sessions/00000000-0000-4000-8000-000000000140/qr?download=true",
  "instructions": []
}
```

<a id="questioncontent"></a>
## QuestionContent

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| stemText | string | Tidak ditandai | minLength=0; maxLength=20000 | Teks stem authoring, bukan JSON stem siswa. |
| options | array<OptionDraft> | Ya | minItems=0; maxItems=5 | 2–5 OptionDraft untuk request; pada hasil ekstraksi kandidat bisa belum lengkap. |
| explanation | string \| null | Tidak ditandai | minLength=0; maxLength=20000 | Opsional pada draft request; wajib tidak kosong saat publish. |
| shuffleAllowed | boolean | Ya | — | Izin mengacak opsi; kirim eksplisit agar urutan bergantung konteks tidak rusak. |
| images | array<QuestionImage> | Tidak ditandai | minItems=0; maxItems=20 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| answerType | string | Tidak ditandai | pattern=SINGLE_CHOICE\|MULTIPLE_CHOICE\|MULTIPLE_CHOICE_EXACT\|TRUE_FALSE_MATRIX\|NUMERIC_SHORT_ANSWER | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| answerPayload | JsonNode | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| passage | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "stemText": "Berapa hasil 2 + 3?",
  "options": [
    {
      "code": "A",
      "text": "4",
      "correct": false,
      "weight": 0
    },
    {
      "code": "B",
      "text": "5",
      "correct": true,
      "weight": 1
    }
  ],
  "explanation": "Dua ditambah tiga sama dengan lima.",
  "shuffleAllowed": false,
  "images": [],
  "answerType": "SINGLE_CHOICE",
  "answerPayload": null,
  "passage": null
}
```

<a id="questionimage"></a>
## QuestionImage

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| fileId | string (uuid) | Ya | — | UUID metadata stored_file sumber. |
| target | string | Ya | minLength=1; pattern=STEM\|OPTION\|EXPLANATION | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| optionCode | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| position | integer (int32) | Tidak ditandai | minimum=0; maximum=19 | Nomor urutan mulai dari 1. |

```json
{
  "fileId": "00000000-0000-4000-8000-000000000130",
  "target": "STEM",
  "optionCode": null,
  "position": 0
}
```

<a id="questionimageresponse"></a>
## QuestionImageResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| assetId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| target | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| optionCode | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| position | integer (int32) | Tidak ditandai | — | Nomor urutan mulai dari 1. |
| url | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "assetId": "00000000-0000-4000-8000-000000000131",
  "target": "STEM",
  "optionCode": null,
  "position": 0,
  "url": "/api/v1/users/current/attempts/00000000-0000-4000-8000-000000000006/questions/1/assets/00000000-0000-4000-8000-000000000131"
}
```

<a id="questionscope"></a>
## QuestionScope

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| subtestName | string | Tidak ditandai | — | Nama subtes. |
| topicId | string \| null (uuid) | Tidak ditandai | — | ID topik; harus sesuai subtes. |
| topicName | string \| null | Tidak ditandai | — | Nama topik; null jika tidak ada. |

```json
{
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "subtestName": "Penalaran Numerik Contoh",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "topicName": "Aritmetika Dasar Contoh"
}
```

<a id="questionsource"></a>
## QuestionSource

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| sourceYear | integer (int32) | Tidak ditandai | — | Tahun sumber 1900–2200 atau null. |
| title | string | Tidak ditandai | — | Judul paket/blueprint. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| questionCount | integer (int64) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |
| publishedCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| usageScope | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| revision | integer (int64) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |
| publishedToStudents | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| practiceQuestionCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000100",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "code": "UTBK_2025_A",
  "sourceYear": 2025,
  "title": "Sumber UTBK 2025 paket A",
  "status": "ACTIVE",
  "questionCount": 100,
  "publishedCount": 80,
  "usageScope": "BOTH",
  "revision": 0,
  "publishedToStudents": false,
  "practiceQuestionCount": 40
}
```

<a id="questionsourceavailability"></a>
## QuestionSourceAvailability

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| source | QuestionSourceAvailabilitySource | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| visibleInPracticeCatalog | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| referencingActiveTryoutCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| warnings | array<string> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| calculatedAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "source": {
    "id": "00000000-0000-4000-8000-000000000026",
    "status": "ACTIVE",
    "revision": 3,
    "usageScope": "BOTH",
    "publishedCount": 120,
    "publishedToStudents": true,
    "practiceConfigured": true,
    "practiceSections": [
      {
        "subtestId": "00000000-0000-4000-8000-000000000003",
        "code": "TWK",
        "name": "Tes Wawasan Kebangsaan",
        "availableCount": 100,
        "questionCount": 15
      }
    ]
  },
  "visibleInPracticeCatalog": true,
  "referencingActiveTryoutCount": 1,
  "warnings": [
    "AFFECTS_PRACTICE_CATALOG",
    "AFFECTS_ACTIVE_TRYOUTS"
  ],
  "calculatedAt": "2026-11-22T07:00:00Z"
}
```

<a id="questionsourceavailabilitysource"></a>
## QuestionSourceAvailabilitySource

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| revision | integer (int64) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |
| usageScope | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| publishedCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| publishedToStudents | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| practiceConfigured | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| practiceSections | array<PracticeSection> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "status": "ACTIVE",
  "revision": 1,
  "usageScope": "Contoh",
  "publishedCount": 1,
  "publishedToStudents": true,
  "practiceConfigured": true,
  "practiceSections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000090",
      "code": "EXAMPLE",
      "name": "Nama contoh",
      "availableCount": 1,
      "questionCount": 1
    }
  ]
}
```

<a id="questionsourcepublicationrequest"></a>
## QuestionSourcePublicationRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| published | boolean | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| practiceSections | array<PracticeSectionRequest> | Tidak ditandai | minItems=1; maxItems=100 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| expectedRevision | integer (int64) | Ya | minimum=0 | Revision yang terakhir diketahui client; >=0. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "published": true,
  "practiceSections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000003",
      "questionCount": 15
    }
  ],
  "expectedRevision": 3,
  "reason": "Materi sudah diperiksa dan siap untuk siswa"
}
```

<a id="questionsourcestatusrequest"></a>
## QuestionSourceStatusRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| status | string | Ya | minLength=1; pattern=ACTIVE\|ARCHIVED | Status resource; baca state machine sesuai attempt/batch/job. |
| expectedRevision | integer (int64) | Ya | minimum=0 | Revision yang terakhir diketahui client; >=0. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "status": "ARCHIVED",
  "expectedRevision": 3,
  "reason": "Menghentikan sumber selama peninjauan materi"
}
```

<a id="questionsummary"></a>
## QuestionSummary

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| versionId | string (uuid) | Tidak ditandai | — | UUID versi soal terbaru yang dikembalikan. |
| version | integer (int32) | Tidak ditandai | — | Nomor versi positif. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| revision | integer (int64) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| examType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| subtest | string | Tidak ditandai | — | Nama subtes. |
| topic | string \| null | Tidak ditandai | — | Nama topik. |
| sourceYear | integer \| null (int32) | Tidak ditandai | — | Tahun sumber 1900–2200 atau null. |
| sourceTitle | string \| null | Tidak ditandai | — | Nama sumber/provenance, maksimal 180 karakter input. |
| stemPreview | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| batchId | string \| null (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000007",
  "code": "Q-EXAMPLE",
  "versionId": "00000000-0000-4000-8000-000000000008",
  "version": 1,
  "status": "DRAFT",
  "revision": 0,
  "category": "UTBK",
  "examType": "TPS",
  "subtest": "Penalaran Numerik",
  "topic": "Aritmetika",
  "sourceYear": 2026,
  "sourceTitle": "Sumber contoh",
  "stemPreview": "Berapa hasil satu tambah satu?",
  "batchId": null
}
```

<a id="quotaproduct"></a>
## QuotaProduct

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| mode | string | Tidak ditandai | — | TRYOUT atau PRACTICE. |
| quotaAmount | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| pointsCost | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| validityDays | integer (int32) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "code": "TRYOUT_PLUS_1",
  "mode": "TRYOUT",
  "quotaAmount": 1,
  "pointsCost": 100,
  "validityDays": 30
}
```

<a id="quotaresponse"></a>
## QuotaResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| dateWib | string (date) | Tidak ditandai | — | Tanggal kuota Asia/Jakarta. |
| used | integer (int32) | Tidak ditandai | — | Start tryout yang sudah memakai kuota tanggal ini. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |
| remaining | integer (int32) | Tidak ditandai | — | Sisa kuota, minimal 0. |

```json
{
  "dateWib": "2026-11-19",
  "used": 1,
  "limit": 2,
  "remaining": 1
}
```

<a id="rankingbuild"></a>
## RankingBuild

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| cohortId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| participantCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| rankedCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| publicationAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "cohortId": "00000000-0000-4000-8000-000000000061",
  "status": "OPEN",
  "participantCount": 0,
  "rankedCount": 0,
  "publicationAt": "2027-01-08T00:00:00Z"
}
```

<a id="rankingentry"></a>
## RankingEntry

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| rank | integer (int32) | Tidak ditandai | — | Peringkat tersimpan. |
| displayName | string | Tidak ditandai | — | Nama tampil pengguna. |
| totalScore | number | Tidak ditandai | — | Indeks latihan tersimpan; null bila belum ada hasil. |
| targetKind | string \| null | Tidak ditandai | — | Jenis target tersimpan hasil mapping kategori. |
| targetInstitution | string \| null | Tidak ditandai | — | Nama institusi target. |
| targetProgram | string \| null | Tidak ditandai | — | Program/jurusan target, boleh null. |
| currentUser | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| previousRank | integer (int32) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| rankDelta | integer (int32) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| previousTotalScore | number \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| scoreDelta | number \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| comparisonAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| rankMovement | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| completedAttempts | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "rank": 1,
  "displayName": "Siswa Contoh",
  "totalScore": 80,
  "targetKind": "CAMPUS",
  "targetInstitution": "Universitas Contoh",
  "targetProgram": "Informatika",
  "currentUser": true,
  "previousRank": 2,
  "rankDelta": 1,
  "previousTotalScore": 75,
  "scoreDelta": 5,
  "comparisonAt": "2026-11-20T17:00:00Z",
  "rankMovement": "UP",
  "completedAttempts": 2
}
```

<a id="rankingpolicy"></a>
## RankingPolicy

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| version | string | Tidak ditandai | — | Nomor versi positif. |
| attemptPolicy | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| scorePolicy | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| tieBreakers | array<string> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| integrityReviewRequired | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "version": "CURRENT_RANK_V1",
  "attemptPolicy": "BEST",
  "scorePolicy": "COHORT_SCORE",
  "tieBreakers": [
    "TOTAL_SCORE_DESC"
  ],
  "integrityReviewRequired": false
}
```

<a id="rankings"></a>
## Rankings

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| cohort | Cohort | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| accessTier | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| leaderboardOptIn | boolean | Tidak ditandai | — | Persetujuan tampil pada leaderboard; diubah lewat PATCH privacy, bukan PATCH profile. |
| totalParticipants | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| accessibleTotal | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |
| items | array<RankingEntry> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| ownRank | RankingEntry \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| scope | RankingScope | Tidak ditandai | — | Metadata subtes/topik soal tanpa kunci atau bobot. |
| statistics | RankingStatistics | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| rankingPolicy | RankingPolicy | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| calculatedAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| publishedAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "cohort": {
    "id": "00000000-0000-4000-8000-000000000061",
    "title": "Tryout UTBK Contoh",
    "category": "UTBK",
    "examTypeId": "00000000-0000-4000-8000-000000000025",
    "formId": "00000000-0000-4000-8000-000000000062",
    "scoringPolicyId": "00000000-0000-4000-8000-000000000070",
    "periodStart": "2026-11-01T00:00:00Z",
    "periodEnd": "2026-12-01T00:00:00Z",
    "attemptPolicy": "BEST",
    "ended": false,
    "cohortType": "WEEKLY_PERFORMANCE",
    "code": "UTBK_2026_11",
    "eventStatus": "OPEN",
    "registrationStart": null,
    "registrationEnd": null,
    "attemptStart": null,
    "attemptEnd": null,
    "publicationAt": null
  },
  "accessTier": "FULL",
  "leaderboardOptIn": true,
  "totalParticipants": 1,
  "accessibleTotal": 1,
  "offset": 0,
  "limit": 20,
  "items": [
    {
      "rank": 1,
      "displayName": "Siswa Contoh",
      "totalScore": 80,
      "targetKind": "CAMPUS",
      "targetInstitution": "Universitas Contoh",
      "targetProgram": "Informatika",
      "currentUser": true,
      "previousRank": 2,
      "rankDelta": 1,
      "previousTotalScore": 75,
      "scoreDelta": 5,
      "comparisonAt": "2026-11-20T17:00:00Z",
      "rankMovement": "UP",
      "completedAttempts": 2
    }
  ],
  "ownRank": {
    "rank": 1,
    "displayName": "Siswa Contoh",
    "totalScore": 80,
    "targetKind": "CAMPUS",
    "targetInstitution": "Universitas Contoh",
    "targetProgram": "Informatika",
    "currentUser": true,
    "previousRank": 2,
    "rankDelta": 1,
    "previousTotalScore": 75,
    "scoreDelta": 5,
    "comparisonAt": "2026-11-20T17:00:00Z",
    "rankMovement": "UP",
    "completedAttempts": 2
  },
  "scope": {
    "type": "GLOBAL",
    "targetKind": null,
    "targetInstitution": null,
    "targetProgram": null,
    "label": "Peringkat Global"
  },
  "statistics": {
    "averageScore": 80,
    "highestScore": 80,
    "lowestScore": 80,
    "completedAttempts": 2,
    "rankedParticipants": 1
  },
  "rankingPolicy": {
    "version": "CURRENT_RANK_V1",
    "attemptPolicy": "BEST",
    "scorePolicy": "COHORT_SCORE",
    "tieBreakers": [
      "TOTAL_SCORE_DESC"
    ],
    "integrityReviewRequired": false
  },
  "calculatedAt": "2026-11-21T07:00:00Z",
  "publishedAt": null
}
```

<a id="rankingscope"></a>
## RankingScope

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| type | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| targetKind | string \| null | Tidak ditandai | — | Jenis target tersimpan hasil mapping kategori. |
| targetInstitution | string \| null | Tidak ditandai | — | Nama institusi target. |
| targetProgram | string \| null | Tidak ditandai | — | Program/jurusan target, boleh null. |
| label | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "type": "GLOBAL",
  "targetKind": null,
  "targetInstitution": null,
  "targetProgram": null,
  "label": "Peringkat Global"
}
```

<a id="rankingstatistics"></a>
## RankingStatistics

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| averageScore | number \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| highestScore | number \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| lowestScore | number \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| completedAttempts | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| rankedParticipants | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "averageScore": 80,
  "highestScore": 80,
  "lowestScore": 80,
  "completedAttempts": 2,
  "rankedParticipants": 1
}
```

<a id="recommendation"></a>
## Recommendation

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| resourceType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| resourceId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| title | string | Tidak ditandai | — | Judul paket/blueprint. |
| reasonCode | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reasonLabel | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "resourceType": "ATTEMPT",
  "resourceId": "00000000-0000-4000-8000-000000000006",
  "title": "Tryout UTBK Contoh",
  "reasonCode": "RESUME_ATTEMPT",
  "reasonLabel": "Lanjutkan sesi yang belum selesai"
}
```

<a id="redemptionrequest"></a>
## RedemptionRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| productCode | string | Ya | minLength=0; maxLength=48 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "productCode": "TRYOUT_PLUS_1"
}
```

<a id="redemptionresponse"></a>
## RedemptionResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| ledgerId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| productCode | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| pointsSpent | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| balance | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| quotaGrantId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| mode | string | Tidak ditandai | — | TRYOUT atau PRACTICE. |
| grantedCount | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| expiresAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "ledgerId": "00000000-0000-4000-8000-000000000161",
  "productCode": "TRYOUT_PLUS_1",
  "pointsSpent": 100,
  "balance": 25,
  "quotaGrantId": "00000000-0000-4000-8000-000000000162",
  "mode": "TRYOUT",
  "grantedCount": 1,
  "expiresAt": "2027-01-27T07:00:00Z"
}
```

<a id="refundrequest"></a>
## RefundRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| amountMinor | integer (int64) | Tidak ditandai | minimum=1 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "amountMinor": 10000,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

<a id="refundresponse"></a>
## RefundResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| orderId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| amountMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| currency | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| createdAt | string (date-time) | Tidak ditandai | — | Timestamp pembuatan record. |
| completedAt | string \| null (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000080",
  "orderId": "00000000-0000-4000-8000-000000000081",
  "amountMinor": 10000,
  "currency": "IDR",
  "status": "PENDING_PROVIDER",
  "createdAt": "2026-11-20T07:00:00Z",
  "completedAt": null
}
```

<a id="registerrequest"></a>
## RegisterRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| email | string (email) | Ya | minLength=0; maxLength=320 | Alamat email akun; bukan provider subject. |
| displayName | string | Ya | minLength=2; maxLength=120 | Nama tampil pengguna. |
| password | string | Ya | minLength=8; maxLength=72 | Password input saja; tidak pernah dikembalikan. Contoh bukan kredensial akun nyata. |

```json
{
  "email": "siswa@example.com",
  "displayName": "Nama Siswa",
  "password": "PasswordAman123!"
}
```

<a id="registration"></a>
## Registration

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| cohortId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| userId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| attemptId | string (uuid) \| null | Tidak ditandai | — | UUID sesi milik akun aktif. |
| registeredAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "cohortId": "00000000-0000-4000-8000-000000000061",
  "userId": "00000000-0000-4000-8000-000000000001",
  "status": "REGISTERED",
  "attemptId": null,
  "registeredAt": "2027-01-02T00:00:00Z"
}
```

<a id="releasebreakdown"></a>
## ReleaseBreakdown

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| subtestName | string | Tidak ditandai | — | Nama subtes. |
| questionCount | integer (int64) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |

```json
{
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "subtestName": "Penalaran Umum",
  "questionCount": 1
}
```

<a id="releasedecisionrequest"></a>
## ReleaseDecisionRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| expectedRevision | integer (int64) | Tidak ditandai | minimum=0 | Revision yang terakhir diketahui client; >=0. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "expectedRevision": 1,
  "reason": "Isi, kunci, dan komposisi sudah diperiksa"
}
```

<a id="releaseitem"></a>
## ReleaseItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| position | integer (int32) | Tidak ditandai | — | Nomor urutan mulai dari 1. |
| questionId | string (uuid) | Tidak ditandai | — | UUID keluarga master setelah kandidat disimpan, selain itu null. |
| questionVersionId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| topicId | string (uuid) \| null | Tidak ditandai | — | ID topik; harus sesuai subtes. |
| sourceItemCode | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| difficulty | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| answerType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "position": 1,
  "questionId": "00000000-0000-4000-8000-000000000007",
  "questionVersionId": "00000000-0000-4000-8000-000000000008",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": null,
  "sourceItemCode": "PU-001",
  "difficulty": "EASY",
  "answerType": "SINGLE_CHOICE"
}
```

<a id="releasepreview"></a>
## ReleasePreview

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| questionSetId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sourceCode | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sourceTitle | string | Tidak ditandai | — | Nama sumber/provenance, maksimal 180 karakter input. |
| usageScope | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| requestedCount | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| eligibleCount | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| excludedCount | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| breakdown | array<ReleaseBreakdown> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "questionSetId": "00000000-0000-4000-8000-000000000100",
  "sourceCode": "CPNS_2027_PAKET_A",
  "sourceTitle": "CPNS Paket A",
  "usageScope": "BOTH",
  "requestedCount": 1,
  "eligibleCount": 1,
  "excludedCount": 0,
  "breakdown": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Umum",
      "questionCount": 1
    }
  ]
}
```

<a id="releaseselectionrequest"></a>
## ReleaseSelectionRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| questionIds | array<string (uuid)> | Tidak ditandai | minItems=0; maxItems=2000 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "questionIds": [
    "00000000-0000-4000-8000-000000000007"
  ]
}
```

<a id="releasesummary"></a>
## ReleaseSummary

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| questionSetId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| sourceCode | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sourceTitle | string | Tidak ditandai | — | Nama sumber/provenance, maksimal 180 karakter input. |
| sourceYear | integer (int32) | Tidak ditandai | — | Tahun sumber 1900–2200 atau null. |
| releaseNumber | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| usageScope | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| revision | integer (int64) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |
| requestedCount | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| itemCount | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| excludedCount | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| createdBy | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| submittedBy | string (uuid) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| approvedBy | string (uuid) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| rejectedBy | string (uuid) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| supersededBy | string (uuid) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| decisionReason | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| createdAt | string (date-time) | Tidak ditandai | — | Timestamp pembuatan record. |
| submittedAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| approvedAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| rejectedAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| updatedAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000130",
  "questionSetId": "00000000-0000-4000-8000-000000000100",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "sourceCode": "CPNS_2027_PAKET_A",
  "sourceTitle": "CPNS Paket A",
  "sourceYear": 2027,
  "releaseNumber": 1,
  "status": "SUBMITTED",
  "usageScope": "BOTH",
  "revision": 1,
  "requestedCount": 110,
  "itemCount": 110,
  "excludedCount": 0,
  "createdBy": "00000000-0000-4000-8000-000000000001",
  "submittedBy": "00000000-0000-4000-8000-000000000001",
  "approvedBy": null,
  "rejectedBy": null,
  "supersededBy": null,
  "decisionReason": null,
  "createdAt": "2026-12-28T07:00:00Z",
  "submittedAt": "2026-12-28T07:00:00Z",
  "approvedAt": null,
  "rejectedAt": null,
  "updatedAt": "2026-12-28T07:00:00Z"
}
```

<a id="resultresponse"></a>
## ResultResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| attemptId | string (uuid) | Tidak ditandai | — | UUID sesi milik akun aktif. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| terminalReason | string | Tidak ditandai | — | null, SUBMITTED, ABANDONED atau TIMED_OUT. |
| method | string \| null | Tidak ditandai | — | Metode scoring BINARY atau OPTION_WEIGHT setelah hasil tersedia. |
| policyVersion | string \| null | Tidak ditandai | — | Identitas policy code:version hasil. |
| totalScore | number \| null | Tidak ditandai | — | Indeks latihan tersimpan; null bila belum ada hasil. |
| details | JsonNode \| null | Tidak ditandai | — | Rincian hasil; bentuk object pada result, string JSON pada history. |
| sections | array<SectionResult> | Tidak ditandai | — | Rincian subtes atau section pada konteks DTO. |
| finalizedAt | string \| null (date-time) | Tidak ditandai | — | Timestamp finalize server; null sebelum sesi ditutup. |
| processing | Processing | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "status": "COMPLETED",
  "terminalReason": "SUBMITTED",
  "method": "BINARY",
  "policyVersion": "DEMO_BINARY:1",
  "totalScore": 33.3333,
  "details": {
    "label": "Indeks latihan PastiSiap; bukan skor resmi",
    "correct": 1,
    "wrong": 0,
    "empty": 2
  },
  "sections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "correct": 1,
      "wrong": 0,
      "empty": 2,
      "points": 1,
      "maxPoints": 3,
      "accuracy": 33.3333
    }
  ],
  "finalizedAt": "2026-11-19T07:05:00Z",
  "processing": {
    "state": "READY",
    "poll": false,
    "retryAfterSeconds": 0,
    "errorCode": null
  }
}
```

<a id="revenue"></a>
## Revenue

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| currency | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| paidGrossMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| refundedMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| netMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| pendingOrders | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "currency": "IDR",
  "paidGrossMinor": 50000,
  "refundedMinor": 0,
  "netMinor": 50000,
  "pendingOrders": 1
}
```

<a id="roledefinition"></a>
## RoleDefinition

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| name | string | Tidak ditandai | — | Nama section/subtes. |
| permissions | array<string> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "code": "EXAMPLE",
  "name": "Nama contoh",
  "permissions": [
    "OWN_PROFILE"
  ]
}
```

<a id="rolesrequest"></a>
## RolesRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| roles | array<string> | Ya | minItems=0; maxItems=3 | Daftar role aplikasi, misalnya CUSTOMER. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "roles": [
    "QUESTION_STAFF"
  ],
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

<a id="savecandidatesrequest"></a>
## SaveCandidatesRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| candidateIds | array<string (uuid)> | Ya | minItems=0; maxItems=100 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "candidateIds": [
    "00000000-0000-4000-8000-000000000022"
  ],
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

<a id="saveworkbookcandidates"></a>
## SaveWorkbookCandidates

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| candidateIds | array<string (uuid)> | Ya | minItems=0; maxItems=100 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "candidateIds": [
    "00000000-0000-4000-8000-000000000103"
  ],
  "reason": "Review sumber dan unggahan soal contoh"
}
```

<a id="scheduledrenewal"></a>
## ScheduledRenewal

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| startsAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| endsAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| plan | MembershipPlan | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "startsAt": "2026-12-01T00:00:00Z",
  "endsAt": "2027-01-01T00:00:00Z",
  "plan": {
    "id": "00000000-0000-4000-8000-000000000060",
    "code": "PREMIUM_MONTH_R1",
    "name": "Premium 1 bulan",
    "months": 1,
    "amountMinor": 39000,
    "currency": "IDR"
  }
}
```

<a id="scoregroup"></a>
## ScoreGroup

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| examType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| policyVersion | string | Tidak ditandai | — | Identitas policy code:version hasil. |
| count | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| average | number | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| trend | array<ScorePoint> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "examType": "TPS",
  "policyVersion": "DEMO_BINARY:1",
  "count": 8,
  "average": 80,
  "trend": [
    {
      "attemptId": "00000000-0000-4000-8000-000000000006",
      "completedAt": "2026-11-21T07:00:00Z",
      "score": 80
    }
  ]
}
```

<a id="scorepoint"></a>
## ScorePoint

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| attemptId | string (uuid) | Tidak ditandai | — | UUID sesi milik akun aktif. |
| completedAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| score | number | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "completedAt": "2026-11-21T07:00:00Z",
  "score": 80
}
```

<a id="scorerules"></a>
## ScoreRules

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| correctPoints | number \| null | Tidak ditandai | minimum=0.0001; maximum=1000 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| wrongPoints | number \| null | Tidak ditandai | minimum=-1000; maximum=1000 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| emptyPoints | number \| null | Tidak ditandai | minimum=-1000; maximum=1000 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "correctPoints": 1,
  "wrongPoints": 0,
  "emptyPoints": 0
}
```

<a id="sectionreadiness"></a>
## SectionReadiness

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| subtestName | string | Tidak ditandai | — | Nama subtes. |
| questionCount | integer (int32) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |
| available | integer (int64) | Tidak ditandai | — | Jumlah stok global terbit, belum mengurangi exposure personal. |
| shortage | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reasons | array<string> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sources | array<SourceMetadata> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| requestedDifficultyTotal | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| difficultyQuotasValid | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| difficultyReadiness | array<DifficultyReadiness> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "subtestId": "00000000-0000-4000-8000-000000000090",
  "subtestName": "Penalaran Numerik",
  "questionCount": 1,
  "available": 1,
  "shortage": 1,
  "reasons": [
    "Contoh"
  ],
  "sources": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "code": "EXAMPLE",
      "title": "Tryout contoh",
      "sourceYear": 2026,
      "status": "ACTIVE",
      "usageScope": "Contoh"
    }
  ],
  "requestedDifficultyTotal": 1,
  "difficultyQuotasValid": true,
  "difficultyReadiness": [
    {
      "difficulty": "Contoh",
      "requested": 1,
      "available": 1,
      "shortage": 1
    }
  ]
}
```

<a id="sectionrequest"></a>
## SectionRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| subtestId | string (uuid) | Ya | — | UUID subtes dalam lingkup exam type. |
| questionCount | integer (int32) | Tidak ditandai | minimum=1; maximum=500 | Jumlah soal diminta pada practice atau kebutuhan section. |
| topicId | string \| null (uuid) | Tidak ditandai | — | ID topik; harus sesuai subtes. |
| sourceYear | integer \| null (int32) | Tidak ditandai | minimum=1900; maximum=2200 | Tahun sumber 1900–2200 atau null. |
| questionSetIds | array<string (uuid)> | Tidak ditandai | minItems=0; maxItems=20 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| difficultyQuotas | array<DifficultyAllocation> | Tidak ditandai | minItems=0; maxItems=3 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| repeatPolicy | string \| null | Tidak ditandai | pattern=UNSEEN_TODAY\|NEVER_SEEN\|RECYCLE_OLDEST | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "questionCount": 3,
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceYear": null,
  "questionSetIds": [
    "00000000-0000-4000-8000-000000000100"
  ],
  "difficultyQuotas": [
    {
      "difficulty": "EASY",
      "count": 1
    },
    {
      "difficulty": "MEDIUM",
      "count": 2
    }
  ],
  "repeatPolicy": "UNSEEN_TODAY"
}
```

<a id="sectionresponse"></a>
## SectionResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| name | string | Tidak ditandai | — | Nama section/subtes. |
| position | integer (int32) | Tidak ditandai | — | Nomor urutan mulai dari 1. |
| questionCount | integer (int32) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |
| available | integer (int64) | Tidak ditandai | — | Jumlah stok global terbit, belum mengurangi exposure personal. |

```json
{
  "id": "00000000-0000-4000-8000-000000000023",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "name": "Penalaran Numerik Contoh",
  "position": 1,
  "questionCount": 3,
  "available": 12
}
```

<a id="sectionresult"></a>
## SectionResult

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| correct | integer (int32) | Tidak ditandai | — | Jumlah jawaban benar dalam subtes, bukan boolean. |
| wrong | integer (int32) | Tidak ditandai | — | Jumlah salah. |
| empty | integer (int32) | Tidak ditandai | — | Jumlah kosong. |
| points | number | Tidak ditandai | — | Poin mentah section. |
| maxPoints | number | Tidak ditandai | — | Jumlah maksimum poin section. |
| accuracy | number | Tidak ditandai | — | Persentase benar, 4 desimal. |

```json
{
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "correct": 1,
  "wrong": 0,
  "empty": 2,
  "points": 1,
  "maxPoints": 3,
  "accuracy": 33.3333
}
```

<a id="servicestatus"></a>
## ServiceStatus

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| service | string | Tidak ditandai | — | Nama aplikasi. |
| timestamp | string (date-time) | Tidak ditandai | — | Timestamp server UTC. |

```json
{
  "status": "UP",
  "service": "pastisiap-backend",
  "timestamp": "2026-11-19T07:00:00Z"
}
```

<a id="sessionresponse"></a>
## SessionResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| attemptId | string (uuid) | Tidak ditandai | — | UUID sesi milik akun aktif. |
| tryoutId | string (uuid) | Tidak ditandai | — | ID blueprint/package; pada practice menunjuk blueprint internal. |
| mode | string | Tidak ditandai | — | TRYOUT atau PRACTICE. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| terminalReason | string \| null | Tidak ditandai | — | null, SUBMITTED, ABANDONED atau TIMED_OUT. |
| serverNow | string (date-time) | Tidak ditandai | — | Waktu server agar frontend menghitung countdown. |
| startedAt | string (date-time) | Tidak ditandai | — | Timestamp mulai server. |
| deadlineAt | string (date-time) | Tidak ditandai | — | Deadline server yang otoritatif. |
| questions | array<Navigation> | Tidak ditandai | — | Navigator {position,answered,flagged,revision}; isi soal dibaca lewat endpoint question. |
| finalizedAt | string \| null (date-time) | Tidak ditandai | — | Timestamp finalize server; null sebelum sesi ditutup. |
| context | CourseContext | Tidak ditandai | — | Konteks tampilan sesi dari blueprint terkait; bukan kunci jawaban. |
| integrity | IntegrityPolicy \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "attemptId": "00000000-0000-4000-8000-000000000006",
  "tryoutId": "00000000-0000-4000-8000-000000000002",
  "mode": "TRYOUT",
  "status": "IN_PROGRESS",
  "terminalReason": null,
  "serverNow": "2026-11-19T07:00:00Z",
  "startedAt": "2026-11-19T07:00:00Z",
  "deadlineAt": "2026-11-19T08:30:00Z",
  "questions": [
    {
      "position": 1,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 2,
      "answered": false,
      "flagged": false,
      "revision": 0
    },
    {
      "position": 3,
      "answered": false,
      "flagged": false,
      "revision": 0
    }
  ],
  "finalizedAt": null,
  "context": {
    "title": "Tryout UTBK - Contoh",
    "category": "UTBK",
    "examType": "Tes Numerik Contoh",
    "topicId": null,
    "topicName": null,
    "sections": [
      {
        "position": 1,
        "subtestId": "00000000-0000-4000-8000-000000000004",
        "name": "Penalaran Numerik Contoh",
        "questionCount": 3
      }
    ]
  },
  "integrity": {
    "violationCount": 0,
    "maximumViolations": 3
  }
}
```

<a id="sessionsection"></a>
## SessionSection

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| position | integer (int32) | Tidak ditandai | — | Nomor urutan mulai dari 1. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| name | string | Tidak ditandai | — | Nama section/subtes. |
| questionCount | integer (int32) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |

```json
{
  "position": 1,
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "name": "Penalaran Numerik Contoh",
  "questionCount": 3
}
```

<a id="sheetmapping"></a>
## SheetMapping

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| sheetName | string | Ya | minLength=0; maxLength=31 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| subtestId | string (uuid) | Ya | — | UUID subtes dalam lingkup exam type. |

```json
{
  "sheetName": "NUMERIK",
  "subtestId": "00000000-0000-4000-8000-000000000004"
}
```

<a id="snapshotresponse"></a>
## SnapshotResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| cohortId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| comparisonPeriod | string (date) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| comparisonAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| entries | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000163",
  "cohortId": "00000000-0000-4000-8000-000000000061",
  "comparisonPeriod": "2026-12-28",
  "comparisonAt": "2026-12-28T07:00:00Z",
  "entries": 50
}
```

<a id="sourcecard"></a>
## SourceCard

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| title | string | Tidak ditandai | — | Judul paket/blueprint. |
| sourceYear | integer (int32) | Tidak ditandai | — | Tahun sumber 1900–2200 atau null. |
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| examType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| usageScope | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| questionCount | integer (int64) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |

```json
{
  "id": "00000000-0000-4000-8000-000000000026",
  "title": "Sumber UTBK 2025 Paket A",
  "sourceYear": 2025,
  "category": "UTBK",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "examType": "SNBT",
  "usageScope": "BOTH",
  "questionCount": 120
}
```

<a id="sourcedetail"></a>
## SourceDetail

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| source | SourceCard | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| mode | string | Tidak ditandai | — | TRYOUT atau PRACTICE. |
| secondsPerQuestion | integer (int32) | Tidak ditandai | — | Durasi teknis per soal dalam detik; saat ini 120. |
| maxPracticeQuestionCount | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sections | array<SourceSection> | Tidak ditandai | — | Rincian subtes atau section pada konteks DTO. |

```json
{
  "source": {
    "id": "00000000-0000-4000-8000-000000000026",
    "title": "Sumber UTBK 2025 Paket A",
    "sourceYear": 2025,
    "category": "UTBK",
    "examTypeId": "00000000-0000-4000-8000-000000000025",
    "examType": "SNBT",
    "usageScope": "BOTH",
    "questionCount": 120
  },
  "mode": "PRACTICE",
  "secondsPerQuestion": 120,
  "maxPracticeQuestionCount": 50,
  "sections": [
    {
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "code": "PU",
      "name": "Penalaran Umum",
      "questionCount": 30
    }
  ]
}
```

<a id="sourceitem"></a>
## SourceItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| questionId | string (uuid) | Tidak ditandai | — | UUID keluarga master setelah kandidat disimpan, selain itu null. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| sourceItemCode | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| latestVersionId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| difficulty | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| archived | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "questionId": "00000000-0000-4000-8000-000000000007",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "sourceItemCode": "PU_Q001",
  "latestVersionId": "00000000-0000-4000-8000-000000000008",
  "status": "PUBLISHED",
  "difficulty": "MEDIUM",
  "archived": false
}
```

<a id="sourcemetadata"></a>
## SourceMetadata

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| title | string | Tidak ditandai | — | Judul paket/blueprint. |
| sourceYear | integer (int32) \| null | Tidak ditandai | — | Tahun sumber 1900–2200 atau null. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| usageScope | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000100",
  "code": "UTBK_2025_A",
  "title": "Sumber UTBK 2025 paket A",
  "sourceYear": 2025,
  "status": "ACTIVE",
  "usageScope": "BOTH"
}
```

<a id="sourcerequest"></a>
## SourceRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| examTypeId | string (uuid) | Ya | — | UUID jenis ujian. |
| code | string | Ya | minLength=1; pattern=[A-Z0-9][A-Z0-9_-]{1,79} | Kode resource atau kode opsi sesuai konteks. |
| sourceYear | integer (int32) | Tidak ditandai | minimum=1900; maximum=2200 | Tahun sumber 1900–2200 atau null. |
| title | string | Ya | minLength=0; maxLength=180 | Judul paket/blueprint. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| usageScope | string | Ya | minLength=1; pattern=PRACTICE\|TRYOUT\|BOTH | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "code": "UTBK_2025_A",
  "sourceYear": 2025,
  "title": "Sumber UTBK 2025 paket A",
  "reason": "Review sumber dan unggahan soal contoh",
  "usageScope": "BOTH"
}
```

<a id="sourcesection"></a>
## SourceSection

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| name | string | Tidak ditandai | — | Nama section/subtes. |
| questionCount | integer (int32) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |

```json
{
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "code": "PU",
  "name": "Penalaran Umum",
  "questionCount": 30
}
```

<a id="sourcestatus"></a>
## SourceStatus

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| status | string | Ya | minLength=1; pattern=ACTIVE\|ARCHIVED | Status resource; baca state machine sesuai attempt/batch/job. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| expectedRevision | integer (int64) \| null | Tidak ditandai | — | Revision yang terakhir diketahui client; >=0. |

```json
{
  "status": "ARCHIVED",
  "reason": "Review sumber dan unggahan soal contoh"
}
```

<a id="staffdashboard"></a>
## StaffDashboard

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| publishedQuestions | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| draftQuestions | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| archivedQuestions | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| imports | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| importsNeedingInput | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| failedImports | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "publishedQuestions": 1,
  "draftQuestions": 1,
  "archivedQuestions": 1,
  "imports": 1,
  "importsNeedingInput": 1,
  "failedImports": 1
}
```

<a id="staffquestionresponse"></a>
## StaffQuestionResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | UUID keluarga master question, bukan UUID versi. |
| versionId | string (uuid) | Tidak ditandai | — | UUID versi soal terbaru yang dikembalikan. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| version | integer (int32) | Tidak ditandai | — | Nomor versi positif. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| topicId | string \| null (uuid) | Tidak ditandai | — | ID topik; harus sesuai subtes. |
| sourceYear | integer \| null (int32) | Tidak ditandai | — | Tahun sumber 1900–2200 atau null. |
| sourceTitle | string \| null | Tidak ditandai | — | Nama sumber/provenance, maksimal 180 karakter input. |
| sourcePage | integer \| null (int32) | Tidak ditandai | — | Halaman sumber mulai 1 atau null pada input manual. |
| content | QuestionContent | Tidak ditandai | — | JSON konten opsi siswa atau QuestionContent authoring sesuai DTO. |

```json
{
  "id": "00000000-0000-4000-8000-000000000007",
  "versionId": "00000000-0000-4000-8000-000000000008",
  "code": "Q-00000000-0000-4000-8000-000000000007",
  "version": 1,
  "status": "DRAFT",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "sourceYear": 2026,
  "sourceTitle": "Contoh PDF PastiSiap",
  "sourcePage": 1,
  "content": {
    "stemText": "Berapa hasil 2 + 3?",
    "options": [
      {
        "code": "A",
        "text": "4",
        "correct": false,
        "weight": 0
      },
      {
        "code": "B",
        "text": "5",
        "correct": true,
        "weight": 1
      }
    ],
    "explanation": "Dua ditambah tiga sama dengan lima.",
    "shuffleAllowed": false,
    "images": [],
    "answerType": "SINGLE_CHOICE",
    "answerPayload": null,
    "passage": null
  }
}
```

<a id="startpracticerequest"></a>
## StartPracticeRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| topicId | string (uuid) \| null | Tidak ditandai | — | ID topik; harus sesuai subtes. |
| category | string \| null | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| subtestId | string (uuid) \| null | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| questionCount | integer (int32) | Ya | minimum=1; maximum=50 | Jumlah soal diminta pada practice atau kebutuhan section. |

```json
{
  "topicId": "00000000-0000-4000-8000-000000000005",
  "questionCount": 3
}
```

<a id="startsourcerequest"></a>
## StartSourceRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| mode | string | Ya | pattern=TRYOUT\|PRACTICE | TRYOUT atau PRACTICE. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| questionCount | integer (int32) | Tidak ditandai | minimum=1; maximum=50 | Jumlah soal diminta pada practice atau kebutuhan section. |

```json
{
  "mode": "PRACTICE",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "questionCount": 10
}
```

<a id="starttryoutrequest"></a>
## StartTryoutRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| tryoutId | string (uuid) | Ya | — | ID blueprint/package; pada practice menunjuk blueprint internal. |

```json
{
  "tryoutId": "00000000-0000-4000-8000-000000000002"
}
```

<a id="statusrequest"></a>
## StatusRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| status | string | Ya | minLength=1; pattern=ACTIVE\|SUSPENDED | Status resource; baca state machine sesuai attempt/batch/job. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "status": "SUSPENDED",
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

<a id="studentdashboard"></a>
## StudentDashboard

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| category | string \| null | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| mode | string \| null | Tidak ditandai | — | TRYOUT atau PRACTICE. |
| totalTryouts | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| totalPractices | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| completed | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| elapsedSeconds | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| currentStreakDays | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| scoreGroups | array<ScoreGroup> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| recentActivity | array<HistoryEntry> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| quota | QuotaResponse | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| membership | Membership | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| dailyGoal | DailyGoal | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| weeklyGoal | WeeklyGoal | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| dailyStudyGoal | DailyStudyGoal | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| points | PointsSummary | Tidak ditandai | — | Poin mentah section. |
| recommendation | Recommendation \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "category": "UTBK",
  "mode": "TRYOUT",
  "totalTryouts": 10,
  "totalPractices": 0,
  "completed": 8,
  "elapsedSeconds": 3600,
  "currentStreakDays": 1,
  "scoreGroups": [
    {
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "examType": "TPS",
      "policyVersion": "DEMO_BINARY:1",
      "count": 8,
      "average": 80,
      "trend": [
        {
          "attemptId": "00000000-0000-4000-8000-000000000006",
          "completedAt": "2026-11-21T07:00:00Z",
          "score": 80
        }
      ]
    }
  ],
  "recentActivity": [
    {
      "attemptId": "00000000-0000-4000-8000-000000000006",
      "tryoutId": "00000000-0000-4000-8000-000000000002",
      "title": "Tryout UTBK Contoh",
      "category": "UTBK",
      "mode": "TRYOUT",
      "status": "COMPLETED",
      "terminalReason": "SUBMITTED",
      "topicId": null,
      "topicName": null,
      "startedAt": "2026-11-21T06:50:00Z",
      "finalizedAt": "2026-11-21T07:00:00Z",
      "totalScore": 80,
      "questionCount": 3,
      "durationSeconds": 5400,
      "processing": {
        "state": "READY",
        "poll": false,
        "retryAfterSeconds": 0,
        "errorCode": null
      }
    }
  ],
  "quota": {
    "dateWib": "2026-11-19",
    "used": 1,
    "limit": 2,
    "remaining": 1
  },
  "membership": {
    "tier": "PREMIUM",
    "startsAt": "2026-11-01T00:00:00Z",
    "endsAt": "2026-12-01T00:00:00Z",
    "plan": {
      "id": "00000000-0000-4000-8000-000000000060",
      "code": "PREMIUM_MONTH_R1",
      "name": "Premium 1 bulan",
      "months": 1,
      "amountMinor": 39000,
      "currency": "IDR"
    },
    "benefits": {
      "fullLeaderboard": true
    },
    "leaderboardPreviewLimit": 3,
    "dailyTryoutLimit": 2,
    "accessEndsAt": "2026-12-01T00:00:00Z",
    "scheduledRenewals": []
  },
  "dailyGoal": {
    "targetQuestions": 30,
    "answeredQuestions": 12,
    "completed": false
  },
  "weeklyGoal": {
    "targetSessions": 7,
    "completedSessions": 1,
    "periodStart": "2026-12-28",
    "periodEnd": "2027-01-03",
    "percentage": 14,
    "completed": false,
    "rewardEligible": false,
    "days": [
      {
        "date": "2026-12-28",
        "day": "MONDAY",
        "completedSessions": 1,
        "studySeconds": 900,
        "active": true
      },
      {
        "date": "2026-12-29",
        "day": "TUESDAY",
        "completedSessions": 0,
        "studySeconds": 0,
        "active": false
      },
      {
        "date": "2026-12-30",
        "day": "WEDNESDAY",
        "completedSessions": 0,
        "studySeconds": 0,
        "active": false
      },
      {
        "date": "2026-12-31",
        "day": "THURSDAY",
        "completedSessions": 0,
        "studySeconds": 0,
        "active": false
      },
      {
        "date": "2027-01-01",
        "day": "FRIDAY",
        "completedSessions": 0,
        "studySeconds": 0,
        "active": false
      },
      {
        "date": "2027-01-02",
        "day": "SATURDAY",
        "completedSessions": 0,
        "studySeconds": 0,
        "active": false
      },
      {
        "date": "2027-01-03",
        "day": "SUNDAY",
        "completedSessions": 0,
        "studySeconds": 0,
        "active": false
      }
    ]
  },
  "dailyStudyGoal": {
    "date": "2026-12-28",
    "targetMinutes": 20,
    "completedSeconds": 900,
    "completedMinutes": 15,
    "percentage": 75,
    "completed": false,
    "rewardEligible": false
  },
  "points": {
    "balance": 125,
    "updatedAt": "2026-12-28T07:00:00Z"
  },
  "recommendation": {
    "resourceType": "ATTEMPT",
    "resourceId": "00000000-0000-4000-8000-000000000006",
    "title": "Tryout UTBK Contoh",
    "reasonCode": "RESUME_ATTEMPT",
    "reasonLabel": "Lanjutkan sesi yang belum selesai"
  }
}
```

<a id="studentprofileresponse"></a>
## StudentProfileResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| email | string | Tidak ditandai | — | Alamat email akun; bukan provider subject. |
| displayName | string | Tidak ditandai | — | Nama tampil pengguna. |
| userType | string | Tidak ditandai | — | Tipe produk; registrasi publik menghasilkan SISWA. |
| schoolName | string \| null | Tidak ditandai | — | Nama sekolah. |
| schoolGrade | string \| null | Tidak ditandai | — | Kelas/tingkat, contoh XII. |
| leaderboardOptIn | boolean | Tidak ditandai | — | Persetujuan tampil pada leaderboard; diubah lewat PATCH privacy, bukan PATCH profile. |
| targetScore | integer \| null (int32) | Tidak ditandai | — | Skor target pilihan pengguna, 0–1000 atau null. |
| targetKind | string \| null | Tidak ditandai | — | Jenis target tersimpan hasil mapping kategori. |
| targetInstitution | string \| null | Tidak ditandai | — | Nama institusi target. |
| targetProgram | string \| null | Tidak ditandai | — | Program/jurusan target, boleh null. |

```json
{
  "id": "00000000-0000-4000-8000-000000000001",
  "email": "siswa@example.com",
  "displayName": "Nama Siswa",
  "userType": "SISWA",
  "schoolName": "SMA Negeri 1 Bandung",
  "schoolGrade": "XII",
  "leaderboardOptIn": false,
  "targetScore": 800,
  "targetKind": "CAMPUS",
  "targetInstitution": "Universitas Contoh",
  "targetProgram": "Informatika"
}
```

<a id="subscriptionresponse"></a>
## SubscriptionResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| starts_at | string (date-time) | Tidak ditandai | — | Awal interval. |
| ends_at | string (date-time) | Tidak ditandai | — | Akhir interval. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| active | boolean | Tidak ditandai | — | Hak/grant masih berlaku saat server membaca. |

```json
{
  "id": "00000000-0000-4000-8000-000000000040",
  "starts_at": "2026-11-01T00:00:00Z",
  "ends_at": "2026-12-01T00:00:00Z",
  "status": "ACTIVE",
  "active": true
}
```

<a id="subtestrequest"></a>
## SubtestRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| examTypeId | string (uuid) | Ya | — | UUID jenis ujian. |
| code | string | Ya | minLength=1; pattern=[A-Z][A-Z0-9_]{1,39} | Kode resource atau kode opsi sesuai konteks. |
| name | string | Ya | minLength=0; maxLength=120 | Nama section/subtes. |
| active | boolean | Ya | — | Hak/grant masih berlaku saat server membaca. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "code": "NUMERIK",
  "name": "Penalaran Numerik",
  "active": true,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh"
}
```

<a id="supportprofile"></a>
## SupportProfile

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| schoolName | string \| null | Tidak ditandai | — | Nama sekolah. |
| schoolGrade | string \| null | Tidak ditandai | — | Kelas/tingkat, contoh XII. |
| targetKind | string \| null | Tidak ditandai | — | Jenis target tersimpan hasil mapping kategori. |
| institution | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| program | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| targetScore | integer \| null (int32) | Tidak ditandai | — | Skor target pilihan pengguna, 0–1000 atau null. |

```json
{
  "schoolName": "Contoh",
  "schoolGrade": "Contoh",
  "targetKind": "Contoh",
  "institution": "Contoh",
  "program": "Contoh",
  "targetScore": 1
}
```

<a id="taxonomyitem"></a>
## TaxonomyItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| parentId | string \| null (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| code | string \| null | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| name | string | Tidak ditandai | — | Nama section/subtes. |
| active | boolean | Tidak ditandai | — | Hak/grant masih berlaku saat server membaca. |

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "parentId": "00000000-0000-4000-8000-000000000090",
  "code": "EXAMPLE",
  "name": "Nama contoh",
  "active": true
}
```

<a id="taxonomyresponse"></a>
## TaxonomyResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| categoryId | string (uuid) | Tidak ditandai | — | UUID kategori. |
| categoryCode | string | Tidak ditandai | — | Kode kategori. |
| categoryName | string | Tidak ditandai | — | Nama kategori. |
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| examTypeCode | string | Tidak ditandai | — | Kode jenis ujian. |
| examTypeName | string | Tidak ditandai | — | Nama jenis ujian. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| subtestName | string | Tidak ditandai | — | Nama subtes. |
| topicId | string \| null (uuid) | Tidak ditandai | — | ID topik; harus sesuai subtes. |
| topicName | string \| null | Tidak ditandai | — | Nama topik; null jika tidak ada. |

```json
{
  "categoryId": "00000000-0000-4000-8000-000000000024",
  "categoryCode": "UTBK",
  "categoryName": "UTBK",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "examTypeCode": "DEMO",
  "examTypeName": "Tes Numerik Contoh",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "subtestName": "Penalaran Numerik Contoh",
  "topicId": "00000000-0000-4000-8000-000000000005",
  "topicName": "Aritmetika Dasar Contoh"
}
```

<a id="taxonomytree"></a>
## TaxonomyTree

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| categories | array<TaxonomyItem> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| examTypes | array<TaxonomyItem> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| subtests | array<TaxonomyItem> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| topics | array<TaxonomyItem> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "categories": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "parentId": "00000000-0000-4000-8000-000000000090",
      "code": "EXAMPLE",
      "name": "Nama contoh",
      "active": true
    }
  ],
  "examTypes": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "parentId": "00000000-0000-4000-8000-000000000090",
      "code": "EXAMPLE",
      "name": "Nama contoh",
      "active": true
    }
  ],
  "subtests": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "parentId": "00000000-0000-4000-8000-000000000090",
      "code": "EXAMPLE",
      "name": "Nama contoh",
      "active": true
    }
  ],
  "topics": [
    {
      "id": "00000000-0000-4000-8000-000000000090",
      "parentId": "00000000-0000-4000-8000-000000000090",
      "code": "EXAMPLE",
      "name": "Nama contoh",
      "active": true
    }
  ]
}
```

<a id="templatesheetdefinition"></a>
## TemplateSheetDefinition

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| position | integer (int32) | Tidak ditandai | — | Nomor urutan mulai dari 1. |
| sheetName | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| subtestName | string | Tidak ditandai | — | Nama subtes. |

```json
{
  "position": 0,
  "sheetName": "NUMERIK",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "subtestName": "Penalaran Numerik"
}
```

<a id="templateversion"></a>
## TemplateVersion

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| version | integer (int32) | Tidak ditandai | — | Nomor versi positif. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| schemaVersion | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| headers | array<string> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sheets | array<TemplateSheetDefinition> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000120",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "version": 1,
  "status": "PUBLISHED",
  "headers": [
    "question_code",
    "topic_id",
    "question_text",
    "option_a",
    "option_b",
    "option_c",
    "option_d",
    "option_e",
    "correct_answer",
    "explanation",
    "difficulty",
    "shuffle_allowed",
    "weight_a",
    "weight_b",
    "weight_c",
    "weight_d",
    "weight_e",
    "question_image",
    "explanation_image"
  ],
  "sheets": [
    {
      "position": 0,
      "sheetName": "NUMERIK",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "subtestName": "Penalaran Numerik"
    }
  ],
  "schemaVersion": 1
}
```

<a id="topiccard"></a>
## TopicCard

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| topic | string | Tidak ditandai | — | Nama topik. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| subtestCode | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| subtest | string | Tidak ditandai | — | Nama subtes. |
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| examType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| questionCount | integer (int64) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |
| ready | boolean | Tidak ditandai | — | Seluruh section mempunyai stok global minimal kebutuhan. |

```json
{
  "id": "00000000-0000-4000-8000-000000000005",
  "topic": "Aritmetika",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "subtestCode": "NUMERIK",
  "subtest": "Penalaran Numerik",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "examType": "TPS",
  "category": "UTBK",
  "questionCount": 12,
  "ready": true
}
```

<a id="topicrequest"></a>
## TopicRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| subtestId | string (uuid) | Ya | — | UUID subtes dalam lingkup exam type. |
| code | string | Ya | minLength=1; pattern=[A-Z][A-Z0-9_]{1,79} | Kode resource atau kode opsi sesuai konteks. |
| name | string | Ya | minLength=0; maxLength=160 | Nama section/subtes. |
| active | boolean | Ya | — | Hak/grant masih berlaku saat server membaca. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "name": "Aritmetika",
  "active": true,
  "reason": "Pemeriksaan operasional berdasarkan tiket dukungan contoh",
  "code": "ARITMETIKA"
}
```

<a id="trialitem"></a>
## TrialItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| topic | string | Ya | minLength=0; maxLength=80 | Nama topik. |
| correct | boolean | Ya | — | Flag benar; pada respons siswa null sebelum scoring/ketika tidak dijawab. |

```json
{
  "topic": "TIU",
  "correct": true
}
```

<a id="trialresult"></a>
## TrialResult

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| category | string | Ya | pattern=UTBK\|CPNS\|KEDINASAN\|SEKOLAH | Kode kategori; filter opsional pada read API. |
| completedAt | string (date-time) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| items | array<TrialItem> | Ya | minItems=5; maxItems=5 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "category": "CPNS",
  "completedAt": "2026-12-30T08:15:00Z",
  "items": [
    {
      "topic": "TWK",
      "correct": true
    },
    {
      "topic": "TIU",
      "correct": false
    },
    {
      "topic": "TIU",
      "correct": true
    },
    {
      "topic": "TKP",
      "correct": false
    },
    {
      "topic": "TKP",
      "correct": true
    }
  ]
}
```

<a id="tryoutcard"></a>
## TryoutCard

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| title | string | Tidak ditandai | — | Judul paket/blueprint. |
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| examType | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| blueprintVersionId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| durationSeconds | integer (int32) | Tidak ditandai | — | Durasi konfigurasi dalam detik. |
| questionCount | integer (int32) | Tidak ditandai | — | Jumlah soal diminta pada practice atau kebutuhan section. |
| ready | boolean | Tidak ditandai | — | Seluruh section mempunyai stok global minimal kebutuhan. |
| attemptCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| latestScore | number \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| latestCompletedAt | string \| null (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| packageNumber | integer (int32) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| editionYear | integer (int32) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| description | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000002",
  "code": "DEMO_TRYOUT",
  "title": "Tryout UTBK Contoh",
  "category": "UTBK",
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "examType": "TPS",
  "blueprintVersionId": "00000000-0000-4000-8000-000000000003",
  "durationSeconds": 5400,
  "questionCount": 3,
  "ready": true,
  "attemptCount": 2,
  "latestScore": 80,
  "latestCompletedAt": "2026-11-21T07:00:00Z",
  "packageNumber": 1,
  "editionYear": 2027,
  "description": "Paket latihan UTBK edisi 2027"
}
```

<a id="tryoutdetail"></a>
## TryoutDetail

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| title | string | Tidak ditandai | — | Judul paket/blueprint. |
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| durationSeconds | integer (int32) | Tidak ditandai | — | Durasi konfigurasi dalam detik. |
| scoringMethod | string | Tidak ditandai | — | Metode policy blueprint. |
| scale | number | Tidak ditandai | — | Skala normalisasi indeks latihan. |
| demo | boolean | Tidak ditandai | — | Menandai blueprint contoh. |
| ready | boolean | Tidak ditandai | — | Seluruh section mempunyai stok global minimal kebutuhan. |
| sections | array<SectionResponse> | Tidak ditandai | — | Rincian subtes atau section pada konteks DTO. |

```json
{
  "id": "00000000-0000-4000-8000-000000000002",
  "title": "Tryout UTBK - Contoh",
  "category": "UTBK",
  "durationSeconds": 5400,
  "scoringMethod": "BINARY",
  "scale": 100,
  "demo": true,
  "ready": true,
  "sections": [
    {
      "id": "00000000-0000-4000-8000-000000000023",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "name": "Penalaran Numerik Contoh",
      "position": 1,
      "questionCount": 3,
      "available": 12
    }
  ]
}
```

<a id="tryoutpage"></a>
## TryoutPage

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<TryoutCard> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| total | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| offset | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| limit | integer (int32) | Tidak ditandai | — | Batas halaman atau kuota sesuai konteks DTO; baca catatan endpoint. |
| counts | object | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "items": [
    {
      "id": "00000000-0000-4000-8000-000000000002",
      "code": "DEMO_TRYOUT",
      "title": "Tryout UTBK Contoh",
      "category": "UTBK",
      "examTypeId": "00000000-0000-4000-8000-000000000025",
      "examType": "TPS",
      "blueprintVersionId": "00000000-0000-4000-8000-000000000003",
      "durationSeconds": 5400,
      "questionCount": 3,
      "ready": true,
      "attemptCount": 2,
      "latestScore": 80,
      "latestCompletedAt": "2026-11-21T07:00:00Z",
      "packageNumber": 1,
      "editionYear": 2027,
      "description": "Paket latihan UTBK edisi 2027"
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 12,
  "counts": {
    "CPNS": 14,
    "UTBK": 22
  }
}
```

<a id="tryoutresponse"></a>
## TryoutResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | UUID blueprint untuk StartTryoutRequest.tryoutId. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| title | string | Tidak ditandai | — | Judul paket/blueprint. |
| category | string | Tidak ditandai | — | Kode kategori; filter opsional pada read API. |
| exam_type | string | Tidak ditandai | — | Nama jenis ujian. |
| blueprint_version_id | string (uuid) | Tidak ditandai | — | UUID versi blueprint aktif. |
| duration_seconds | integer (int32) | Tidak ditandai | — | Durasi versi blueprint dalam detik. |
| question_count | integer (int64) | Tidak ditandai | — | Jumlah soal per paket/topik. |
| attempt_count | integer (int64) | Tidak ditandai | — | Jumlah sesi pada keluarga blueprint ini, termasuk versi sebelumnya. |
| latest_score | number \| null | Tidak ditandai | — | Skor terbaru pada keluarga blueprint ini lintas versi, atau null. |
| latest_completed_at | string \| null (date-time) | Tidak ditandai | — | Timestamp hasil terakhir pada versi ini atau null. |

```json
{
  "id": "00000000-0000-4000-8000-000000000002",
  "code": "DEMO_TRYOUT",
  "title": "Tryout UTBK - Contoh",
  "category": "UTBK",
  "exam_type": "Tes Numerik Contoh",
  "blueprint_version_id": "00000000-0000-4000-8000-000000000003",
  "duration_seconds": 5400,
  "question_count": 3,
  "attempt_count": 0,
  "latest_score": null,
  "latest_completed_at": null
}
```

<a id="updatestudentprofilerequest"></a>
## UpdateStudentProfileRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| displayName | string | Tidak ditandai | minLength=2; maxLength=120 | Nama tampil pengguna. |
| schoolName | string \| null | Tidak ditandai | minLength=0; maxLength=180 | Nama sekolah. |
| schoolGrade | string \| null | Tidak ditandai | minLength=0; maxLength=32 | Kelas/tingkat, contoh XII. |
| targetCategory | string \| null | Tidak ditandai | minLength=0; maxLength=24; enum=UTBK/CPNS/KEDINASAN/SEKOLAH | Kategori form: UTBK/CPNS/KEDINASAN/SEKOLAH. |
| targetInstitution | string \| null | Tidak ditandai | minLength=0; maxLength=180 | Nama institusi target. |
| targetProgram | string \| null | Tidak ditandai | minLength=0; maxLength=180 | Program/jurusan target, boleh null. |
| targetScore | integer \| null (int32) | Tidak ditandai | minimum=0; maximum=1000 | Skor target pilihan pengguna, 0–1000 atau null. |

```json
{
  "displayName": "Nama Siswa",
  "schoolName": "SMA Negeri 1 Bandung",
  "schoolGrade": "XII",
  "targetCategory": "UTBK",
  "targetInstitution": "Universitas Contoh",
  "targetProgram": "Informatika",
  "targetScore": 800
}
```

<a id="updatevoucherrequest"></a>
## UpdateVoucherRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| planId | string (uuid) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| discountMinor | integer (int64) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| startsAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| endsAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| totalQuota | integer (int32) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| perAccountLimit | integer (int32) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| active | boolean \| null | Tidak ditandai | — | Hak/grant masih berlaku saat server membaca. |
| showToStudents | boolean \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| showBanner | boolean \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| showPopup | boolean \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| repeatAfterDays | integer \| null (int32) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "totalQuota": 150,
  "active": false,
  "repeatAfterDays": null,
  "reason": "Promo akhir tahun yang sudah disetujui"
}
```

<a id="uploadhistoryitem"></a>
## UploadHistoryItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| inputFormat | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| originalName | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sourceTitle | string | Tidak ditandai | — | Nama sumber/provenance, maksimal 180 karakter input. |
| createdAt | string (date-time) | Tidak ditandai | — | Timestamp pembuatan record. |
| uploader | UploadUploader | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| jobStatus | string \| null | Tidak ditandai | — | Status pekerjaan terpisah dari status batch. |
| candidateCount | integer (int32) | Tidak ditandai | — | Total kandidat. |
| validCount | integer (int32) | Tidak ditandai | — | Kandidat tanpa validationErrors. |
| invalidCount | integer (int32) | Tidak ditandai | — | Kandidat yang masih mempunyai error. |
| savedQuestionCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| revision | integer (int64) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |
| deletedAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| permissions | UploadPermissions | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| invalidUnsavedCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| validUnsavedCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| draftCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| publishedCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| poolEligibleCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| snapshotToken | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000020",
  "inputFormat": "XLSM",
  "originalName": "SNBT_TO9.xlsm",
  "sourceTitle": "SNBT TO9",
  "createdAt": "2026-11-22T01:00:00Z",
  "uploader": {
    "id": "00000000-0000-4000-8000-000000000001",
    "displayName": "Tim Konten"
  },
  "status": "READY",
  "jobStatus": "SUCCEEDED",
  "candidateCount": 160,
  "validCount": 116,
  "invalidCount": 44,
  "savedQuestionCount": 12,
  "revision": 3,
  "deletedAt": null,
  "permissions": {
    "canDelete": true,
    "deleteBlockedReason": null,
    "canRestore": false,
    "restoreBlockedReason": "NOT_IN_TRASH"
  },
  "invalidUnsavedCount": 44,
  "validUnsavedCount": 104,
  "draftCount": 2,
  "publishedCount": 10,
  "poolEligibleCount": 10,
  "snapshotToken": "example-snapshot-token"
}
```

<a id="uploadmutation"></a>
## UploadMutation

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| expectedRevision | integer (int64) | Ya | minimum=0 | Revision yang terakhir diketahui client; >=0. |
| reason | string | Ya | minLength=0; maxLength=500 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "expectedRevision": 3,
  "reason": "Bersihkan unggahan testing yang sudah diperiksa"
}
```

<a id="uploadpermissions"></a>
## UploadPermissions

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| canDelete | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| deleteBlockedReason | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| canRestore | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| restoreBlockedReason | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "canDelete": true,
  "deleteBlockedReason": null,
  "canRestore": false,
  "restoreBlockedReason": "NOT_IN_TRASH"
}
```

<a id="uploaduploader"></a>
## UploadUploader

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| displayName | string | Tidak ditandai | — | Nama tampil pengguna. |

```json
{
  "id": "00000000-0000-4000-8000-000000000001",
  "displayName": "Tim Konten"
}
```

<a id="useranalysisitem"></a>
## UserAnalysisItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| email | string | Tidak ditandai | — | Alamat email akun; bukan provider subject. |
| displayName | string | Tidak ditandai | — | Nama tampil pengguna. |
| userType | string | Tidak ditandai | — | Tipe produk; registrasi publik menghasilkan SISWA. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| roles | array<string> | Tidak ditandai | — | Daftar role aplikasi, misalnya CUSTOMER. |
| emailVerifiedAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| createdAt | string (date-time) | Tidak ditandai | — | Timestamp pembuatan record. |
| updatedAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| activeSubscription | ActiveSubscription \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| learning | LearningSummary | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| lastActivity | LastActivity \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| orders | array<OrderCurrencySummary> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000001",
  "email": "siswa@example.com",
  "displayName": "Nama Siswa",
  "userType": "SISWA",
  "status": "ACTIVE",
  "roles": [
    "CUSTOMER"
  ],
  "emailVerifiedAt": null,
  "createdAt": "2026-12-01T00:00:00Z",
  "updatedAt": "2026-12-28T07:00:00Z",
  "activeSubscription": {
    "status": "ACTIVE",
    "planCode": "PREMIUM_MONTH_R1",
    "planName": "Premium 1 bulan",
    "startsAt": "2026-12-01T00:00:00Z",
    "endsAt": "2027-01-01T00:00:00Z"
  },
  "learning": {
    "totalAttempts": 10,
    "completedAttempts": 8,
    "averageScore": 75,
    "attemptsLastSevenDays": 3
  },
  "lastActivity": {
    "occurredAt": "2026-12-28T07:00:00Z",
    "type": "ATTEMPT",
    "title": "Tryout UTBK Contoh"
  },
  "orders": [
    {
      "currency": "IDR",
      "totalMinor": 39000,
      "totalOrders": 1,
      "paidOrders": 1,
      "pendingOrders": 0,
      "currencyExponent": 0
    }
  ]
}
```

<a id="userattempt"></a>
## UserAttempt

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| title | string | Tidak ditandai | — | Judul paket/blueprint. |
| mode | string | Tidak ditandai | — | TRYOUT atau PRACTICE. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| terminalReason | string \| null | Tidak ditandai | — | null, SUBMITTED, ABANDONED atau TIMED_OUT. |
| startedAt | string (date-time) | Tidak ditandai | — | Timestamp mulai server. |
| finalizedAt | string \| null (date-time) | Tidak ditandai | — | Timestamp finalize server; null sebelum sesi ditutup. |
| score | number \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000090",
  "title": "Tryout contoh",
  "mode": "TRYOUT",
  "status": "ACTIVE",
  "terminalReason": "SUBMITTED",
  "startedAt": "2026-11-20T07:00:00Z",
  "finalizedAt": "2026-11-20T07:00:00Z",
  "score": 1
}
```

<a id="userdetail"></a>
## UserDetail

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| account | AdminUserResponse | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| profile | SupportProfile | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| attemptCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| orderCount | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "account": {
    "id": "00000000-0000-4000-8000-000000000001",
    "email": "petugas@example.com",
    "displayName": "Petugas Contoh",
    "userType": "INTERNAL",
    "status": "ACTIVE",
    "roles": [
      "QUESTION_STAFF"
    ],
    "createdAt": "2026-11-20T07:00:00Z",
    "updatedAt": "2026-11-20T07:00:00Z"
  },
  "profile": {
    "schoolName": "Contoh",
    "schoolGrade": "Contoh",
    "targetKind": "Contoh",
    "institution": "Contoh",
    "program": "Contoh",
    "targetScore": 1
  },
  "attemptCount": 1,
  "orderCount": 1
}
```

<a id="userprofileresponse"></a>
## UserProfileResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| email | string | Tidak ditandai | — | Alamat email akun; bukan provider subject. |
| displayName | string | Tidak ditandai | — | Nama tampil pengguna. |
| userType | string | Tidak ditandai | — | Tipe produk; registrasi publik menghasilkan SISWA. |
| roles | array<string> | Tidak ditandai | — | Daftar role aplikasi, misalnya CUSTOMER. |

```json
{
  "id": "00000000-0000-4000-8000-000000000001",
  "email": "siswa@example.com",
  "displayName": "Nama Siswa",
  "userType": "SISWA",
  "roles": [
    "CUSTOMER"
  ]
}
```

<a id="validationissue"></a>
## ValidationIssue

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| message | string | Tidak ditandai | — | Pesan error aman untuk client. |

```json
{
  "code": "EXPLANATION_KEY_MISMATCH",
  "message": "Jawaban di pembahasan berbeda dengan kunci atau skor 5"
}
```

<a id="versionsummary"></a>
## VersionSummary

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| version | integer (int32) | Tidak ditandai | — | Nomor versi positif. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| revision | integer (int64) | Tidak ditandai | — | Revision jawaban terakhir; 0 jika belum ada row. |
| createdBy | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| createdAt | string (date-time) | Tidak ditandai | — | Timestamp pembuatan record. |

```json
{
  "id": "00000000-0000-4000-8000-000000000008",
  "version": 1,
  "status": "DRAFT",
  "revision": 0,
  "createdBy": "00000000-0000-4000-8000-000000000001",
  "createdAt": "2026-11-20T07:00:00Z"
}
```

<a id="virtualaccountpresentation"></a>
## VirtualAccountPresentation

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|

```json
{
  "type": "VIRTUAL_ACCOUNT",
  "bank": "bca",
  "accountNumber": "00000000000",
  "instructions": []
}
```

<a id="visitoreventaccepted"></a>
## VisitorEventAccepted

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| replayed | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| occurredAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000165",
  "replayed": false,
  "occurredAt": "2026-12-28T07:00:00Z"
}
```

<a id="visitoreventitem"></a>
## VisitorEventItem

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| visitorId | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| occurredAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| source | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| type | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| path | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000165",
  "visitorId": "0123456789abcdef",
  "occurredAt": "2026-12-28T07:00:00Z",
  "source": "instagram",
  "type": "ACCESS",
  "path": "/paket"
}
```

<a id="visitoreventrequest"></a>
## VisitorEventRequest

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| clientEventId | string (uuid) | Ya | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| visitorId | string | Ya | minLength=0; maxLength=128 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| source | string | Ya | minLength=1; pattern=[A-Za-z0-9._:-]{1,80} | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| type | string | Ya | minLength=1; pattern=ACCESS\|REGISTRATION\|CHECKOUT\|EXAM_SESSION | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| path | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| orderId | string (uuid) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| occurredAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "clientEventId": "00000000-0000-4000-8000-000000000164",
  "visitorId": "visitor-contoh",
  "source": "instagram",
  "type": "ACCESS",
  "path": "/paket",
  "orderId": null,
  "occurredAt": "2026-12-28T07:00:00Z"
}
```

<a id="visitorsource"></a>
## VisitorSource

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| source | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| accessEvents | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| uniqueVisitors | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| registrations | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| checkouts | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| paidOrders | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| examSessions | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| uniqueExamParticipants | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "source": "instagram",
  "accessEvents": 120,
  "uniqueVisitors": 80,
  "registrations": 12,
  "checkouts": 6,
  "paidOrders": 4,
  "examSessions": 20,
  "uniqueExamParticipants": 10
}
```

<a id="visitorsummary"></a>
## VisitorSummary

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| generatedAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| from | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| to | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| timezone | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| totals | VisitorTotals | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| revenue | array<Money> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sources | array<VisitorSource> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "generatedAt": "2026-12-28T07:00:00Z",
  "from": "2026-12-01T00:00:00Z",
  "to": "2027-01-01T00:00:00Z",
  "timezone": "Asia/Jakarta",
  "totals": {
    "accessEvents": 120,
    "uniqueVisitors": 80,
    "registrations": 12,
    "checkouts": 6,
    "paidOrders": 4,
    "examSessions": 20,
    "uniqueExamParticipants": 10
  },
  "revenue": [
    {
      "currency": "IDR",
      "amountMinor": 156000,
      "currencyExponent": 0
    }
  ],
  "sources": [
    {
      "source": "instagram",
      "accessEvents": 120,
      "uniqueVisitors": 80,
      "registrations": 12,
      "checkouts": 6,
      "paidOrders": 4,
      "examSessions": 20,
      "uniqueExamParticipants": 10
    }
  ]
}
```

<a id="visitortotals"></a>
## VisitorTotals

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| accessEvents | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| uniqueVisitors | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| registrations | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| checkouts | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| paidOrders | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| examSessions | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| uniqueExamParticipants | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "accessEvents": 120,
  "uniqueVisitors": 80,
  "registrations": 12,
  "checkouts": 6,
  "paidOrders": 4,
  "examSessions": 20,
  "uniqueExamParticipants": 10
}
```

<a id="voucherdiscount"></a>
## VoucherDiscount

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| originalAmountMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| discountMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "code": "HEMAT10",
  "originalAmountMinor": 39000,
  "discountMinor": 10000
}
```

<a id="voucheroffer"></a>
## VoucherOffer

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| discountMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| endsAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| showBanner | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| showPopup | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| repeatAfterDays | integer (int32) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| plan | OfferPlan | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "code": "HEMAT10",
  "discountMinor": 10000,
  "endsAt": "2027-01-31T16:59:59Z",
  "showBanner": true,
  "showPopup": true,
  "repeatAfterDays": 3,
  "plan": {
    "id": "00000000-0000-4000-8000-000000000060",
    "name": "Premium 1 bulan",
    "months": 1,
    "amountMinor": 39000,
    "currency": "IDR"
  }
}
```

<a id="voucheroffersresponse"></a>
## VoucherOffersResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| items | array<VoucherOffer> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "items": [
    {
      "code": "HEMAT10",
      "discountMinor": 10000,
      "endsAt": "2027-01-31T16:59:59Z",
      "showBanner": true,
      "showPopup": true,
      "repeatAfterDays": 3,
      "plan": {
        "id": "00000000-0000-4000-8000-000000000060",
        "name": "Premium 1 bulan",
        "months": 1,
        "amountMinor": 39000,
        "currency": "IDR"
      }
    }
  ]
}
```

<a id="voucherresponse"></a>
## VoucherResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| code | string | Tidak ditandai | — | Kode resource atau kode opsi sesuai konteks. |
| planId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| discountMinor | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| startsAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| endsAt | string (date-time) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| totalQuota | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| perAccountLimit | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| active | boolean | Tidak ditandai | — | Hak/grant masih berlaku saat server membaca. |
| archivedAt | string (date-time) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| reserved | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| used | integer (int64) | Tidak ditandai | — | Start tryout yang sudah memakai kuota tanggal ini. |
| available | integer (int64) | Tidak ditandai | — | Jumlah stok global terbit, belum mengurangi exposure personal. |
| showToStudents | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| showBanner | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| showPopup | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| repeatAfterDays | integer (int32) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000141",
  "code": "HEMAT10",
  "planId": "00000000-0000-4000-8000-000000000060",
  "discountMinor": 10000,
  "startsAt": "2026-12-28T07:00:00Z",
  "endsAt": "2027-01-31T16:59:59Z",
  "totalQuota": 100,
  "perAccountLimit": 1,
  "active": true,
  "archivedAt": null,
  "reserved": 1,
  "used": 4,
  "available": 95,
  "showToStudents": true,
  "showBanner": true,
  "showPopup": true,
  "repeatAfterDays": 3
}
```

<a id="webhookresponse"></a>
## WebhookResponse

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| accepted | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| verified | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| orderStatus | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "accepted": true,
  "verified": true,
  "orderStatus": "PAID"
}
```

<a id="weeklyday"></a>
## WeeklyDay

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| date | string (date) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| day | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| completedSessions | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| studySeconds | integer (int64) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| active | boolean | Tidak ditandai | — | Hak/grant masih berlaku saat server membaca. |

```json
{
  "date": "2026-12-28",
  "day": "MONDAY",
  "completedSessions": 1,
  "studySeconds": 900,
  "active": true
}
```

<a id="weeklygoal"></a>
## WeeklyGoal

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| targetSessions | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| completedSessions | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| periodStart | string (date) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| periodEnd | string (date) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| percentage | integer (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| completed | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| rewardEligible | boolean | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| days | array<WeeklyDay> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "targetSessions": 7,
  "completedSessions": 1,
  "periodStart": "2026-12-28",
  "periodEnd": "2027-01-03",
  "percentage": 14,
  "completed": false,
  "rewardEligible": false,
  "days": [
    {
      "date": "2026-12-28",
      "day": "MONDAY",
      "completedSessions": 1,
      "studySeconds": 900,
      "active": true
    },
    {
      "date": "2026-12-29",
      "day": "TUESDAY",
      "completedSessions": 0,
      "studySeconds": 0,
      "active": false
    },
    {
      "date": "2026-12-30",
      "day": "WEDNESDAY",
      "completedSessions": 0,
      "studySeconds": 0,
      "active": false
    },
    {
      "date": "2026-12-31",
      "day": "THURSDAY",
      "completedSessions": 0,
      "studySeconds": 0,
      "active": false
    },
    {
      "date": "2027-01-01",
      "day": "FRIDAY",
      "completedSessions": 0,
      "studySeconds": 0,
      "active": false
    },
    {
      "date": "2027-01-02",
      "day": "SATURDAY",
      "completedSessions": 0,
      "studySeconds": 0,
      "active": false
    },
    {
      "date": "2027-01-03",
      "day": "SUNDAY",
      "completedSessions": 0,
      "studySeconds": 0,
      "active": false
    }
  ]
}
```

<a id="workbookimport"></a>
## WorkbookImport

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| questionSetId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| fileId | string (uuid) | Tidak ditandai | — | UUID metadata stored_file sumber. |
| inputFormat | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| candidateCount | integer (int32) | Tidak ditandai | — | Total kandidat. |
| validCount | integer (int32) | Tidak ditandai | — | Kandidat tanpa validationErrors. |
| invalidCount | integer (int32) | Tidak ditandai | — | Kandidat yang masih mempunyai error. |
| errorCode | string \| null | Tidak ditandai | — | Kode error batch atau null. |
| jobStatus | string \| null | Tidak ditandai | — | Status pekerjaan terpisah dari status batch. |
| createdAt | string (date-time) | Tidak ditandai | — | Timestamp pembuatan record. |
| sheets | array<WorkbookSheet> | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| templateVersionId | string (uuid) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| originalName | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| uploader | UploadUploader | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| errorDetail | string \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| submittedReleaseId | string (uuid) \| null | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "id": "00000000-0000-4000-8000-000000000101",
  "questionSetId": "00000000-0000-4000-8000-000000000100",
  "fileId": "00000000-0000-4000-8000-000000000021",
  "inputFormat": "XLSX",
  "status": "READY",
  "candidateCount": 2,
  "validCount": 2,
  "invalidCount": 0,
  "errorCode": null,
  "jobStatus": "SUCCEEDED",
  "createdAt": "2026-11-21T07:00:00Z",
  "sheets": [
    {
      "id": "00000000-0000-4000-8000-000000000102",
      "sheetName": "NUMERIK",
      "subtestId": "00000000-0000-4000-8000-000000000004",
      "sheetIndex": 0,
      "status": "READY",
      "candidateCount": 2,
      "invalidCount": 0
    }
  ],
  "templateVersionId": "00000000-0000-4000-8000-000000000120",
  "errorDetail": null,
  "submittedReleaseId": null,
  "originalName": "soal-utbk.xlsx",
  "uploader": {
    "id": "00000000-0000-4000-8000-000000000001",
    "displayName": "Tim Konten"
  }
}
```

<a id="workbookmetadata"></a>
## WorkbookMetadata

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| questionSetId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| sheets | array<SheetMapping> | Tidak ditandai | minItems=1; maxItems=30 | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| examTypeId | string (uuid) | Tidak ditandai | — | UUID jenis ujian. |
| sourceYear | integer (int32) | Tidak ditandai | minimum=1900; maximum=2200 | Tahun sumber 1900–2200 atau null. |
| sourceTitle | string | Tidak ditandai | minLength=0; maxLength=180 | Nama sumber/provenance, maksimal 180 karakter input. |
| usageScope | string | Tidak ditandai | pattern=PRACTICE\|TRYOUT\|BOTH | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| templateVersionId | string (uuid) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |

```json
{
  "examTypeId": "00000000-0000-4000-8000-000000000025",
  "templateVersionId": "00000000-0000-4000-8000-000000000120",
  "sourceYear": 2026,
  "sourceTitle": "UTBK 2026 Paket A",
  "usageScope": "PRACTICE"
}
```

<a id="workbooksheet"></a>
## WorkbookSheet

| Key | Tipe JSON | Wajib input | Batas dari schema | Makna |
|---|---|---|---|---|
| id | string (uuid) | Tidak ditandai | — | Identitas resource/record pada konteks DTO. |
| sheetName | string | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| subtestId | string (uuid) | Tidak ditandai | — | UUID subtes dalam lingkup exam type. |
| sheetIndex | integer \| null (int32) | Tidak ditandai | — | Data sesuai konteks resource; lihat contoh dan endpoint pemakai. |
| status | string | Tidak ditandai | — | Status resource; baca state machine sesuai attempt/batch/job. |
| candidateCount | integer (int32) | Tidak ditandai | — | Total kandidat. |
| invalidCount | integer (int32) | Tidak ditandai | — | Kandidat yang masih mempunyai error. |

```json
{
  "id": "00000000-0000-4000-8000-000000000102",
  "sheetName": "NUMERIK",
  "subtestId": "00000000-0000-4000-8000-000000000004",
  "sheetIndex": 0,
  "status": "READY",
  "candidateCount": 2,
  "invalidCount": 0
}
```

