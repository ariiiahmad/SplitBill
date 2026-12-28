# SplitBill

Aplikasi Android (Kotlin, Jetpack Compose) untuk membagi tagihan makan bersama. Bahasa Indonesia, mata uang Rupiah.

## Fitur
- Input item dari foto struk (OCR ML Kit, offline) atau manual. Hasil OCR bisa diedit.
- Bagi rata, atau bagi per item (tiap orang punya porsi per menu).
- Diskon, service charge, dan pajak (persen atau nominal). Urutan: diskon, lalu service, lalu pajak dari (subtotal - diskon + service).
- Biaya dibagi proporsional dengan metode sisa terbesar, sehingga jumlah semua orang selalu sama dengan total.
- Bagikan hasil ke WhatsApp (teks) atau Excel (.xlsx).
- Riwayat tagihan disimpan di perangkat (Room) dan bisa dihapus.
- Ringkasan riwayat: total per nama dari tagihan yang dipilih, bisa dibagikan ke WhatsApp atau Excel.

## Build
Butuh JDK 17 dan Android SDK 34.

```
./gradlew testDebugUnitTest   # unit test
./gradlew assembleDebug       # APK di app/build/outputs/apk/debug/
```

## Struktur
- `domain/` model dan perhitungan (Kotlin murni, ada unit test)
- `ocr/` parser struk dan pemindai ML Kit
- `export/` teks WhatsApp, penulis .xlsx, dan intent berbagi
- `data/` Room
- `ui/` layar Compose dan ViewModel

## Batasan
- Parser struk bersifat heuristik; format struk yang tidak lazim mungkin salah terbaca, jadi hasilnya perlu diperiksa.
- Belum diuji di perangkat atau emulator.
