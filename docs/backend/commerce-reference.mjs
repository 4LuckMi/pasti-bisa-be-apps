// Checkout, pembayaran Midtrans, dan voucher.
import {allowNull, id, page} from './reference-helpers.mjs';

export function extendCommerceReference({schemas, examples: e, add}) {
  const at = '2026-12-28T07:00:00Z';
  const order = id(140);
  const qrPath = `/api/v1/checkout-sessions/${order}/qr`;
  const reason = 'Promo akhir tahun yang sudah disetujui';

  Object.assign(e, {
    CheckoutRequest: {planId: id(60), paymentMethod: 'QRIS', voucherCode: 'HEMAT10'},
    VoucherDiscount: {code: 'HEMAT10', originalAmountMinor: 39000, discountMinor: 10000},
    PaymentPresentation: {},
    PaymentInstruction: {title: 'Contoh judul', steps: ['Contoh langkah']},
    QrCodePresentation: {type: 'QR_CODE', imageUrl: qrPath, downloadUrl: qrPath + '?download=true', instructions: []},
    VirtualAccountPresentation: {type: 'VIRTUAL_ACCOUNT', bank: 'bca', accountNumber: '00000000000', instructions: []},
    BillPaymentPresentation: {type: 'BILL_PAYMENT', billerCode: '00000', billKey: '000000000000', instructions: []},
    EWalletPresentation: {type: 'E_WALLET', wallet: 'GOPAY', deeplinkUrl: 'https://example.com/pay', fallbackUrl: null, instructions: []},
    AccessGrant: {startsAt: at, endsAt: '2027-01-28T07:00:00Z'},
    MidtransNotification: {order_id: order, transaction_id: 'example-transaction-001', transaction_status: 'settlement', status_code: '200',
      gross_amount: '29000.00', signature_key: '0'.repeat(128), fraud_status: 'accept'},
    WebhookResponse: {accepted: true, verified: true, orderStatus: 'PAID'},
    PaymentMethodItem: {code: 'QRIS', displayName: 'QRIS', category: 'QR_CODE', enabled: true, paymentFlow: 'CORE_API'},
    CreateVoucherRequest: {code: 'HEMAT10', planId: id(60), discountMinor: 10000, startsAt: at, endsAt: '2027-01-31T16:59:59Z',
      totalQuota: 100, perAccountLimit: 1, active: true, showToStudents: true, showBanner: true, showPopup: true, repeatAfterDays: 3, reason},
    UpdateVoucherRequest: {totalQuota: 150, active: false, repeatAfterDays: null, reason},
    VoucherResponse: {id: id(141), code: 'HEMAT10', planId: id(60), discountMinor: 10000, startsAt: at, endsAt: '2027-01-31T16:59:59Z',
      totalQuota: 100, perAccountLimit: 1, active: true, archivedAt: null, reserved: 1, used: 4, available: 95, showToStudents: true, showBanner: true, showPopup: true, repeatAfterDays: 3}
  });
  e.CheckoutSession = {id: order, status: 'PENDING', planId: id(60), planCode: 'PREMIUM_MONTH_R1', planName: 'Premium 1 bulan', planMonths: 1, paymentMethod: 'QRIS', paymentFlow: 'CORE_API',
    amountMinor: 29000, currency: 'IDR', provider: 'MIDTRANS', providerReference: order, snapToken: null, redirectUrl: null,
    expiresAt: '2026-12-29T07:00:00Z', presentation: e.QrCodePresentation, createdAt: at, voucher: e.VoucherDiscount};
  e.PaymentStatus = {id: order, status: 'PAID', provider: 'MIDTRANS', providerReference: order, amountMinor: 29000, currency: 'IDR',
    updatedAt: at, accessGrant: e.AccessGrant};
  e.PaymentMethodsResponse = {selectionEnabled: true, items: [e.PaymentMethodItem]};
  e.PageResponseVoucherResponse = page(e.VoucherResponse);

  allowNull(schemas, {
    CheckoutRequest: ['paymentMethod', 'voucherCode'],
    CheckoutSession: ['paymentMethod', 'snapToken', 'redirectUrl', 'expiresAt', 'presentation', 'voucher'],
    PaymentStatus: ['accessGrant'],
    MidtransNotification: ['transaction_id', 'transaction_status', 'fraud_status'],
    VoucherResponse: ['archivedAt', 'repeatAfterDays'],
    CreateVoucherRequest: ['showToStudents', 'showBanner', 'showPopup', 'repeatAfterDays'],
    UpdateVoucherRequest: ['planId', 'discountMinor', 'startsAt', 'endsAt', 'totalQuota', 'perAccountLimit', 'active',
      'showToStudents', 'showBanner', 'showPopup', 'repeatAfterDays']
  });

  const checkout = 'Checkout dan pembayaran';
  add('GET', '/api/v1/payment-methods', 'Daftar metode pembayaran', checkout, 'customer', 'PaymentMethodsResponse',
    'Mengembalikan semua metode yang dikenal backend. enabled menunjukkan apakah metode itu diizinkan konfigurasi server.',
    {notes: ['Jika selectionEnabled=false, siswa memilih metode di halaman Snap Midtrans dan paymentMethod pada checkout diabaikan.',
      'paymentFlow=CORE_API berarti instruksi bayar tampil di aplikasi. SNAP_REDIRECT berarti siswa diarahkan ke redirectUrl.']});
  add('POST', '/api/v1/checkout-sessions', 'Buat checkout paket', checkout, 'customer', 'CheckoutSession',
    'Membuat order dari harga paket di server lalu meminta transaksi ke Midtrans. Voucher opsional memotong harga dan memesan kuotanya.',
    {status: 201, request: 'CheckoutRequest', idempotency: true,
      errors: ['400 IDEMPOTENCY_KEY_REQUIRED', '400 PAYMENT_METHOD_REQUIRED', '400 INVALID_VOUCHER_CODE', '404 PLAN_NOT_FOUND', '409 IDEMPOTENCY_CONFLICT',
        '409 CHECKOUT_IN_PROGRESS', '409 VOUCHER_QUOTA_EXHAUSTED', '409 VOUCHER_ACCOUNT_LIMIT_REACHED', '422 PAYMENT_METHOD_NOT_AVAILABLE',
        '422 PLAN_NOT_PAYABLE', '422 VOUCHER_NOT_AVAILABLE', '422 VOUCHER_DISCOUNT_INVALID', '502 PAYMENT_PROVIDER_ERROR', '503 PAYMENT_PROVIDER_NOT_CONFIGURED'],
      notes: ['Untuk mencoba ulang setelah timeout atau CHECKOUT_IN_PROGRESS, kirim Idempotency-Key dan body yang sama agar order tidak ganda.',
        'Order dibuat dengan batas 24 jam. Setelah transaksi dibuat, expiresAt mengikuti hasil dari penyedia pembayaran.',
        'presentation hanya terisi pada CORE_API. snapToken dan redirectUrl hanya terisi pada SNAP_REDIRECT.']});
  add('GET', '/api/v1/checkout-sessions/{id}', 'Baca checkout sendiri', checkout, 'customer', 'CheckoutSession',
    'Membaca order milik akun beserta instruksi bayar yang tersimpan.',
    {errors: ['404 ORDER_NOT_FOUND'], notes: ['Hanya membaca database, tidak menanyakan status ke Midtrans.']});
  add('GET', '/api/v1/checkout-sessions/{id}/qr', 'Gambar QR pembayaran', checkout, 'customer', null,
    'Meneruskan gambar QR dari Midtrans untuk order Core API yang masih PENDING dan belum kedaluwarsa.',
    {binary: true, mime: 'image/png', errors: ['404 ORDER_NOT_FOUND', '502 PAYMENT_PROVIDER_ERROR'],
      notes: ['Tambahkan ?download=true agar browser menyimpannya sebagai payment-qr.png.']});
  add('GET', '/api/v1/payments/{id}', 'Status pembayaran', checkout, 'customer', 'PaymentStatus',
    'Membaca status order milik akun. accessGrant berisi masa akses setelah pembayaran diterima.',
    {errors: ['404 ORDER_NOT_FOUND'],
      notes: ['id adalah ID order dari checkout.', 'Status dari alur checkout: PENDING, PAID, EXPIRED, CANCELLED, atau FAILED.']});
  add('POST', '/api/v1/payments/{id}/refresh', 'Perbarui status pembayaran', checkout, 'customer', 'PaymentStatus',
    'Menanyakan status terbaru ke Midtrans untuk order PENDING, lalu mengembalikan status yang tersimpan.',
    {errors: ['404 ORDER_NOT_FOUND', '502 PAYMENT_PROVIDER_ERROR'],
      notes: ['Dalam 5 detik setelah pengecekan terakhir, status tersimpan dikembalikan tanpa menghubungi Midtrans.']});
  add('POST', '/api/v1/payments/webhooks/midtrans', 'Notifikasi Midtrans', checkout, 'public', 'WebhookResponse',
    'Dipanggil server Midtrans. Backend memeriksa signature, lalu mengambil status langsung dari Midtrans sebelum mengubah order.',
    {request: 'MidtransNotification', csrfExempt: true,
      errors: ['413 PAYLOAD_TOO_LARGE', '429 RATE_LIMITED', '502 PAYMENT_STATUS_UNAVAILABLE', '502 PAYMENT_PROVIDER_ERROR'],
      notes: ['Bukan untuk frontend. Tidak memakai session atau CSRF; keasliannya diperiksa dari signature_key.',
        'Signature salah atau order tidak dikenal tetap dijawab 200 dengan accepted=false dan verified=false.',
        'Notifikasi berulang tidak menggandakan akses. Batasnya 120 permintaan per menit per IP dan body 16 KB.']});

  const vouchers = 'Admin voucher';
  const voucherErrors = ['422 INVALID_VOUCHER_PERIOD', '422 INVALID_VOUCHER_QUOTA', '422 VOUCHER_PLAN_INVALID', '422 VOUCHER_DISCOUNT_INVALID'];
  add('GET', '/api/v1/admin/vouchers', 'Daftar voucher', vouchers, 'admin', 'PageResponseVoucherResponse',
    'Daftar voucher beserta kuota yang sedang dipesan, sudah dipakai, dan masih tersedia.',
    {notes: ['Voucher arsip hanya tampil jika includeArchived=true.']});
  add('GET', '/api/v1/admin/vouchers/{id}', 'Detail voucher', vouchers, 'admin', 'VoucherResponse',
    'Membaca satu voucher, termasuk yang sudah diarsipkan.', {errors: ['404 VOUCHER_NOT_FOUND']});
  add('POST', '/api/v1/admin/vouchers', 'Buat voucher', vouchers, 'admin', 'VoucherResponse',
    'Membuat voucher potongan nominal untuk satu versi paket. Aksi dicatat di audit.',
    {status: 201, request: 'CreateVoucherRequest', example: {...e.VoucherResponse, reserved: 0, used: 0, available: 100},
      errors: ['400 INVALID_VOUCHER_CODE', '409 VOUCHER_CODE_EXISTS', ...voucherErrors],
      notes: ['Kode disimpan huruf besar, 2-40 karakter: huruf, angka, tanda hubung, atau garis bawah.', 'Potongan harus menyisakan nominal yang tetap dibayar.']});
  add('PATCH', '/api/v1/admin/vouchers/{id}', 'Ubah voucher', vouchers, 'admin', 'VoucherResponse',
    'Mengubah sebagian aturan voucher. Field yang tidak dikirim atau null tetap memakai nilai lama. Kode tidak bisa diubah.',
    {request: 'UpdateVoucherRequest', example: {...e.VoucherResponse, totalQuota: 150, active: false, available: 145, repeatAfterDays: null},
      errors: ['404 VOUCHER_NOT_FOUND', '409 VOUCHER_ARCHIVED', ...voucherErrors]});
  add('DELETE', '/api/v1/admin/vouchers/{id}', 'Arsipkan voucher', vouchers, 'admin', null,
    'Mengarsipkan voucher tanpa menghapus riwayat pemakaiannya.',
    {status: 204, errors: ['404 VOUCHER_NOT_FOUND'], notes: ['Pengulangan tetap menghasilkan 204.']});
}
