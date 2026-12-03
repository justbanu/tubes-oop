# Follow-up audit 009: temuan 1–3

Pengguna menyetujui 1–3. Ketiganya telah diterapkan tanpa commit, merge, push,
dependency baru, atau perubahan aset. Referensi: justbanu/ngnorblast 0018189.

## Perubahan

- `src/main/java/nangor/gui/Sprites.java`: gambar prosedural terrain, karakter,
  Draco, bom, power-up, warning, serangan, dan ledakan dari referensi.
- `src/main/java/nangor/gui/Theme.java`: palet gameplay terpisah dari GameTheme menu.
- `src/main/java/nangor/gui/Particles.java`: efek ledakan, damage, pecahan, pickup,
  enemy mati, dan boss terluka; efek referensi yang tidak dipakai tidak disalin.
- `src/main/java/nangor/gui/SwingRenderer.java`: layering terrain/entitas,
  interpolasi posisi, arah dari perpindahan, shield, nomor pemain, efek, dan overlay.
- `src/main/java/nangor/gui/GameplayHud.java`: timer/skor, nyawa, bomb, range,
  speed, remote, shield, serta health/fase/state Draco. Status juga tersedia
  dalam accessible description.
- `src/main/java/nangor/gui/GameWindow.java`: HUD/legenda/footer gameplay baru,
  panggilan advance dari timer controller lama, dan reset visual saat mulai.
- `src/main/java/nangor/gui/GameController.java`: reset visual saat restart sah.
- `src/main/java/nangor/core/GameSnapshot.java` dan `GameEngine.java`: terrain
  immutable sebelum overlay entitas, ID dan status sliding bomb. Tidak ada perubahan
  aturan domain, input, damage, fuse, atau scoring.
- `src/test/java/nangor/gui/GuiRenderTest.java`: render tiga ukuran, efek/reset
  partikel, interpolasi tanpa mengubah posisi domain, pause/resume, reset, HUD,
  kontras teks, terrain immutable dan ID bomb stabil.
- `src/test/java/nangor/gui/GuiSmokeTest.java`: assertion WIN mengikuti HUD baru.
- `src/test/java/nangor/core/TerminalRendererTest.java`: fixture snapshot baru;
  assertion output terminal tetap sama.
- `README.md`, `BONUSES.md`, `DESIGN.md`: menjelaskan renderer dan lifecycle baru.
- `anti-slop/audit-009-2026-12-03.md`: audit awal; dokumen ini hasil tindak lanjut.

## Delivery Gate

- Hard Gate PASS: `make test` selesai exit 0, termasuk javac --release 17
  -Xlint:all -Werror. RulesTest 21/21, integration, terminal, campaign, bonus,
  render, intro, dan transition lulus. Native GuiSmokeTest juga selesai exit 0:
  intro dengan Enter native, fade menu, help, editor/load/save/undo/apply/error,
  co-op/single-player, input simultan, shields, bombs, pause/resume, restart,
  timeout LOSE, campaign WIN, kembali ke menu/intro, keluar dan timer berhenti.
  Tombol tetap Swing dengan keyboard/focus/disabled states. Kontras TEXT/GOLD/
  BLUE/CYAN terhadap PANEL diuji >= 4.5. Aturan web/mobile tidak berlaku.
- Purpose Gate PASS: gradient/shadow memberi volume sprite referensi; efek
  menandai ledakan, pickup, atau damage. Nomor pemain, bentuk heart/bomb, dan
  legenda memberi makna selain warna. HUD hanya menampilkan data snapshot.
  Intro/menu/PNG/font/fade tidak diubah; tidak ada aset baru yang dihasilkan.
- Liveliness PASS: arah gameplay tercatat ENERGY 2 / RHYTHM 1 / MOTION 2 di
  DESIGN.md. Arena menjadi fokus, panel status berada di atas, kontrol di bawah.
  Motif terrain taman/Draco dipertahankan melalui gambar prosedural referensi.
  Screenshot menu.png, intro-window.png, coop-minimum.png, dan effects.png
  diperiksa; menu/intro tetap memakai desain lama dan arena proporsional.
- Craftsmanship/Quality Locks PASS: screenshot ukuran minimum 820x760 diperiksa,
  HUD co-op, legenda, dan tombol terbaca. GuiRenderTest menguji arena 756x540,
  420x300, 1000x500. Pause membekukan posisi tampil dan waktu efek; restart
  membersihkan interpolasi/partikel. Tidak ada timer/thread View baru. Input,
  error dialog, keyboard, terminal dan MVC dipertahankan. `git diff --check` lulus.

## Batas verifikasi

Smoke GUI mengoperasikan callback Swing dan Enter native, bukan sesi bermain
dua manusia. Ghosting keyboard, screen reader nyata, dan OS lain belum diuji.
Efek dibaca dari perubahan snapshot; ini bukan migrasi seluruh sistem event atau
engine ngnorblast. Interpolasi visual mengikuti posisi tile otoritatif engine.
Tidak ada klaim benchmark FPS/performa. File untracked milik pengguna tidak diubah.
