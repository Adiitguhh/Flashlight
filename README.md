# Senter (Android)

Aplikasi senter sederhana dengan Jetpack Compose.

## Fitur
- Tombol **ON / OFF**
- **Kecerahan 0–100%** (slider) — butuh Android 13+ (API 33) dan HP yang mendukung
- **Kedipan**: Mati, Pelan (1 dtk), Sedang (0,5 dtk), Cepat (0,25 dtk), Sangat cepat (0,1 dtk)
- **Tile Quick Settings** untuk toggle cepat (Android 13+ bisa ditambah lewat tombol di aplikasi)
- Tetap menyala/berkedip saat aplikasi ditutup (foreground service + notifikasi "Matikan")
- Pengaturan kecerahan & kedipan tersimpan

## Cara build
1. Buka folder ini di **Android Studio** (Ladybug atau lebih baru), tunggu Gradle sync.
2. Jalankan di HP asli (emulator biasanya tidak punya flash).
3. APK: *Build > Build APK(s)*.

## Upload ke GitHub
```bash
git init
git add .
git commit -m "Senter app"
git branch -M main
git remote add origin https://github.com/USERNAME/senter.git
git push -u origin main
```

## Struktur
- `FlashlightStore.kt` — state bersama (on/off, kecerahan, kedipan)
- `Torch.kt` — kontrol lampu flash (CameraManager)
- `FlashlightService.kt` — menjalankan senter & kedipan di latar belakang
- `FlashlightTileService.kt` — tile Quick Settings
- `MainActivity.kt` — tampilan aplikasi
