# NDISKA HDR CAMERA 4K

Project Android Studio (Kotlin) untuk aplikasi kamera dan peningkatan ketajaman foto.

## Fitur versi awal
- Preview kamera depan/belakang dengan CameraX.
- Pengambilan foto pada kualitas maksimum yang disediakan perangkat.
- Pemilih foto dari galeri.
- Penajaman ringan yang menjaga kanal warna, tanpa face replacement.
- Penyimpanan ke Pictures/NDISKA HDR.

## Membuat APK
1. Buka folder project ini dengan Android Studio.
2. Tunggu Gradle Sync selesai dan pastikan koneksi internet tersedia untuk mengunduh dependensi.
3. Pilih Build > Build Bundle(s) / APK(s) > Build APK(s).
4. APK debug tersedia di `app/build/outputs/apk/debug/app-debug.apk`.

## Catatan penting
Versi awal ini belum melakukan computational HDR multi-frame atau AI super-resolution. Label 4K adalah nama aplikasi; resolusi foto asli mengikuti sensor dan kemampuan perangkat. Filter penajaman tidak dapat memulihkan detail yang memang tidak tertangkap kamera. Uji pada perangkat Android sebelum distribusi.
