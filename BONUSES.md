# Bonus Nangor Blast

Jalankan `make gui`, atau `java -jar build/nangor-blast.jar --gui` setelah `make build`.
GUI Swing memakai engine yang sama dengan terminal. Tidak ada dependency runtime tambahan.
Map asli dan konfigurasi bawaan tetap tersedia. Pilih `Map asli` di menu untuk kembali dari map buatan.

## B01: GUI

`gui/GameWindow.java` menyediakan menu, pilihan satu pemain/co-op, pilihan Bomb Kick, cara bermain,
HUD kedua pemain, status Draco, pause/resume, restart, menu, serta skor akhir WIN/LOSE.
`gui/SwingRenderer.java` menggambar arena dengan `Sprites` prosedural Java2D; `GameplayHud` menampilkan status.
Sprites, palet gameplay, dan partikel diadaptasi dari `justbanu/ngnorblast` commit `0018189`.
Interpolasi dan efek tinggal di View, memakai timer controller yang sudah ada, membeku saat pause,
dan dibersihkan saat start/restart. Engine tetap menentukan posisi tile, collision, fuse, dan damage.
Karakter, block, bomb, item, warning, dan attack dibedakan melalui bentuk sprite; pemain memiliki nomor 1/2.
Legenda grafis, label HUD, nama sel editor, dan petunjuk menjelaskan objek tanpa mengandalkan warna.
GUI memakai MVC: `GameController` memiliki engine, timer, status tombol ditekan/dilepas,
pilihan map, serta pengiriman command. `GameWindow` menyusun komponen dan menampilkan snapshot;
`SwingRenderer` menggambar arena. Model tetap `GameEngine` dan kelas domain `core`.
Semua perubahan engine terjadi pada Swing EDT; controller menjalankan `pulse()` dan mengirim
snapshot immutable ke View. Kehilangan fokus atau membuka petunjuk menjeda permainan.

`gui/GameAssets.java` memuat 31 gambar dari resource JAR. Background dan logo dipakai pada menu;
Arena, HUD, legenda Cara Bermain, serta grid/palet Map Maker memakai gambar prosedural.
HUD menyediakan potret/nyawa/selector bomb per pemain dan timer tengah, dengan Pixelify Sans.
Tombol Menu atau P/Escape membuka panel jeda di arena yang diredupkan; Lanjut, Ulangi,
Cara Bermain, dan Menu Awal berada pada panel jeda. Footer menampilkan tujuan, legenda, kontrol P1,
dan kontrol P2 hanya saat co-op. HUD pemain tidak memakai panel kotak besar; selector bomb berada
di samping potret/nyawa dan teks Api/Speed diperbesar. Selector bomb berada di controller,
melewati Remote terkunci, serta dinonaktifkan saat pause atau pemain habis nyawa.
Panel/tombol jeda memakai ulang PNG menu-settings-panel, intro-button, dan menu-button-hover;
caption tetap teks Swing, tombol disabled diredupkan dan tidak dapat diklik.
Renderer menyimpan cache BufferedImage lantai/dinding/peti sesuai ukuran/HiDPI dan terrain;
rune/exit/item/entitas tetap beranimasi. HUD menyimpan border/ikon dan memperbarui nilai terlihat
yang berubah saja (timer/cooldown per detik). Controller melewati snapshot/render berulang ketika
PAUSED/WIN/LOSE, tetapi tetap memproses transisi intro/menu dan command. Tidak ada thread baru.
Partikel dekoratif ledakan dipusatkan pada bomb, 16 per burst dengan batas 400;
luas ledakan dan damage engine tidak berubah.
Gambar dengan alpha dipangkas ke batas konten dalam memori. Cache menyimpan sprite maksimal 256 px,
logo/tombol intro/aset menu maksimal 1000 px, dan background maksimal 1920 px. Skala pixel art menggunakan nearest-neighbor.
PNG asli tidak ditimpa. Semua aset wajib tersedia; startup GUI melaporkan aset yang gagal dimuat.
Makefile dan Maven mengemas hanya `assets/*.png`, sehingga metadata `.DS_Store` tidak ikut masuk JAR.

Renderer menggambar floor/static tile, warning/attack/ledakan, bomb aktif, enemy, lalu pemain dan shield.
Bomb yang dipasang tetap digambar di bawah pemain; perisai dan nomor pemain berada di atas sprite.
Ledakan menggunakan gambar center/horizontal/vertical berdasarkan tile pusat dan hubungan antar-flame.
Menu, toolbar, dan Map Maker memakai tombol bertema kebun yang tetap berupa JButton dengan focus,
hover, pressed, disabled, serta kontrol keyboard. Mengganti gambar memerlukan build dan restart aplikasi.

GUI dibuka dengan `IntroScreen`: layar hitam memudar menuju `intro-background.png` selama 1,2 detik,
ditambah lapisan gelap dan pusat yang lebih gelap agar siluet tetap samar. `intro-button.png` muncul
dari detik 0,9 hingga 1,5 dengan teks Java `Mulai Permainan`. Hover/fokus memberi underline/penanda;
pressed menggeser papan dan teks sedikit ke bawah. Tombol baru aktif setelah fade selesai.
Logo Nangor Blast ditampilkan di atas tombol Mulai, dengan tombol Keluar di bawahnya. Kedua tombol
memakai PNG, ukuran, font, warna, hover/fokus, pressed, serta timing fade yang sama.
Klik Mulai atau Enter saat fokus awal membuka menu lama, tanpa memulai engine/gameplay.
Tab berpindah antara Mulai dan Keluar; Enter/Spasi menjalankan tombol terfokus. Keluar menutup
jendela melalui dispose, sehingga listener yang sudah ada menghentikan timer GUI.
Intro memakai timer GUI yang sudah ada dan monotonic clock; tidak membuat thread/timer tambahan.
Setelah membuka menu, intro tidak diulang saat kembali dari permainan. Binding Enter berada pada
panel intro sehingga tidak aktif setelah panel disembunyikan; tidak ada default button yang bocor ke menu.

Perpindahan intro ke menu memakai `MenuTransition` pada glass pane: intro meredup selama 400 ms,
card berpindah ketika hitam penuh, lalu menu diterangkan selama 900 ms. Overlay menangkap input
mouse/keyboard selama 1,3 detik dan menghilang sesudah selesai. Timer GUI yang sama memperbarui
fade dengan monotonic clock; tidak ada timer/thread baru. MenuTransitionTest memeriksa alpha awal,
titik hitam pergantian card, fade-in, input blocking, satu kali switch, dan pelepasan overlay.

Tombol intro menggunakan Pixelify Sans Regular lokal pada `assets/font/PixelifySans-Regular.ttf`,
ukuran 28 pt dengan warna krem #FFF4D7. Font dimuat sekali melalui `Font.createFont`, lalu dipakai
langsung tanpa registrasi atau instalasi font OS. Kesalahan file font dilaporkan saat preload GUI.
Makefile dan Maven menyertakan TTF/OTF serta teks lisensi di `assets/font` ke resource JAR.
`assets/font/OFL.txt` disalin dari repositori resmi Google Fonts:
https://raw.githubusercontent.com/google/fonts/main/ofl/pixelifysans/OFL.txt
IntroScreenTest memeriksa family font yang benar, cakupan karakter tulisan, resource font/lisensi
di JAR, dan kontras teks pada area papan PNG baru yang lebih gelap.

Menu memakai empat tombol kayu vertikal: Mulai permainan, Map Maker, Cara bermain, Kembali.
Font menu memakai Pixelify Sans; teks tujuan/perisai tetap tersedia di Cara bermain, sehingga
tidak memenuhi panel menu. Papan `menu-settings-panel.png` memuat map aktif dan tombol Reset,
co-op, dan Bomb Kick. Checkbox memakai `checkbox-off.png` dan `checkbox-on.png`; status tetap
berasal dari JCheckBox native. Reset mengembalikan map awal. Kembali mengulang intro tanpa
menghapus pilihan map/mode, dan Keluar tetap tersedia di intro.
Renderer papan dipakai bersama oleh intro dan menu melalui GameTheme.woodenButton; hover/fokus
memakai `menu-button-hover.png` dan caption putih, normal memakai `intro-button.png` dan caption krem.
GuiRenderTest memeriksa kontras normal/hover serta area teks pada papan pengaturan.

## Kontrol GUI

| Aksi | Pemain 1 | Pemain 2 |
|---|---|---|
| Bergerak | WASD | Panah |
| Pasang bomb | Spasi | Enter |
| Normal / Pumped / Remote | 1 / 2 / 3 | J / K / L |
| Detonasi Remote milik sendiri | Q | / |
| Perisai aktif | Shift | Ctrl |
| Jeda / lanjut | P atau Escape | P atau Escape |

Gerak memakai status tombol ditekan/dilepas per pemain, sehingga dua arah dari dua pemain bisa
diproses dalam frame yang sama. Menu jeda memfokuskan Lanjut; setelah resume/restart fokus kembali
ke arena. Menutup petunjuk mempertahankan pause dan mengembalikan fokus ke panel jeda.
Tab tetap dapat dipakai untuk mengakses kontrol native; pada tombol yang sedang fokus, Spasi
menjalankan tombol tersebut. Klik atau Tab kembali ke arena untuk memakai Spasi sebagai aksi bomb.

## B02: Bomb Kick

GUI mengaktifkan Bomb Kick secara default; checkbox menu dapat menonaktifkannya.
Terminal memakai `--kick`. Bergerak menuju bomb menendang bomb ke arah tersebut jika tile berikutnya
kosong; pemain tetap di tile semula. Bomb kemudian bergerak satu tile tiap 100 ms hingga terhalang
block, batas map, bomb lain, enemy, atau pemain hidup. Semua jenis bomb dapat ditendang.
Fuse, jangkauan, pemilik, dan damage tidak berubah. Remote tetap tanpa fuse, dan dapat didetonasi
pemilik saat meluncur. Memasuki ledakan yang masih aktif memicu chain reaction. Pause membekukan slide.
Implementasi ada di `core/Bomb.java` dan `core/GameEngine.java`.

## B03: Map Maker

`MapDraft` merupakan Model editor, `MapEditor` merupakan View, dan `MapEditorController`
mengatur edit/undo, validasi, simpan/muat, konfirmasi perubahan, serta penerapan map ke menu.
Validasi dan penulisan file atomik tetap berada pada Model; dialog tetap berada pada View.

Buka `Map Maker`, pilih jenis tile, lalu klik sel; Tab dan Spasi juga dapat dipakai.
Tile yang tersedia: jalan, dinding, destructible, reinforced, player, enemy, Draco, exit, dan lima power-up.
`Urungkan` mengembalikan hingga 100 edit terakhir. `Validasi` menjelaskan kesalahan map.
`Simpan map` / `Muat map` memakai satu file UTF-8 `.map` berisi 10 baris, masing-masing 14 karakter.
`Pakai map` menerapkan map valid ke menu; pemain kemudian dapat memulai satu pemain atau co-op.
Untuk memuat langsung saat startup, gunakan `--map FILE`, dengan atau tanpa `--gui`.

Aturan map: tepi berupa `#`; tepat satu P, lima E, satu B, satu X; minimal satu D, satu R, dan satu r.
Remote harus dapat dicapai tanpa menghancurkan block. Enemy harus memiliki tetangga terbuka untuk
rute patrol. Semua enemy, boss, exit, dan power-up harus terhubung setelah D/R dihancurkan.
Enemy bergantian CHASE/PATROL berdasarkan urutan baris dan memakai dua waypoint bertetangga.
Arena Draco dibuat dari radius dua tile di sekitar spawn boss, dibatasi interior map.
Layout yang memenuhi validasi masih perlu dimainkan untuk memastikan cukup waktu dan nyaman.
Mode co-op juga memerlukan tile spawn tambahan yang terhubung dan kosong dari item/enemy.

File invalid tidak mengganti map aktif atau menimpa file tersimpan. Penyimpanan memvalidasi dahulu,
menulis file sementara pada direktori tujuan, lalu mengganti file tujuan secara atomik jika filesystem
mendukungnya. Penggantian file yang sudah ada meminta konfirmasi. Menutup/memuat editor dengan
perubahan yang belum disimpan juga meminta konfirmasi untuk mencegah hilangnya pekerjaan.

## B04: Local Multiplayer

Pilih `Dua pemain (co-op)` di menu atau tambahkan `--coop` saat startup.
Pemain kedua muncul di tile kosong terdekat tanpa mengambil power-up saat spawn.
Nyawa, posisi, kecepatan, bomb terpilih, kapasitas bomb, jangkauan, remote unlock, dan perisai bersifat personal.
Power-up hanya berlaku untuk pengambil. Kapasitas menghitung bomb milik masing-masing, termasuk
masa ledakan 500 ms. Remote hanya meledakkan bomb milik sendiri; chain reaction tetap dapat memicu bomb siapa pun.

Skor dan timer dipakai bersama. Ledakan dan semua pola Draco dapat melukai kedua pemain.
Enemy chase dan Draco memilih pemain hidup terdekat; kedua pemain dapat memicu arena boss.
Pemain yang kehabisan nyawa tidak dapat beraksi dan tidak menghalangi tile. LOSE jika seluruh pemain
kehabisan nyawa atau timer nol. WIN jika seluruh enemy/boss kalah dan satu pemain hidup mencapai X.
Bonus nyawa WIN menjumlahkan nyawa kedua pemain; bonus timer diberikan sekali.
Restart memulihkan kedua pemain dan menghapus seluruh upgrade/bomb/perisai/cooldown.

Terminal juga menyediakan co-op: P1 WASD, Spasi/B, 1/2/3, Q, V untuk perisai;
P2 panah, Enter, J/K/L, /, C untuk perisai. GUI direkomendasikan untuk gerak dengan tombol ditahan bersamaan;
terminal mengikuti auto-repeat keyboard OS dan membaca byte melalui antrean.

## B05: Lima design pattern

| Pola | Tujuan | Penerapan |
|---|---|---|
| Strategy | Mengganti perilaku gerak musuh dengan kontrak yang sama | `MovementStrategy`, `PatrolStrategy`, `ChaseStrategy`; dipanggil `NormalEnemy.update()` |
| Factory Method | Membuat jenis bomb dengan fuse dan aturan berbeda | Implementasi `BombType.create()` menghasilkan `NormalBomb`, `PumpedBomb`, `RemoteBomb` |
| Command | Menyatukan input dan eksekusi aksi oleh pemilik state | `GameCommand.Move`, `Select`, `Action`, `ForPlayer`; dipakai GUI dan `KeyBindings` terminal |
| Adapter | Mengadaptasi snapshot game ke komponen Swing melalui kontrak renderer yang sama | `SwingRenderer extends JPanel implements Renderer`; menggambar `GameSnapshot` dengan Java2D |
| Memento | Membatalkan perubahan editor tanpa memaparkan state yang dapat dimutasi | `MapDraft.Memento` menyimpan salinan immutable baris sebelum edit; `undo()` memulihkannya |

Pola dipakai pada fitur nyata, bukan kelas kosong untuk menambah jumlah pola.
Penilaian bonus tetap mengikuti penjelasan dan penilaian asisten.

## BXX: Perisai aktif

Pemain mengaktifkan perisai yang melindungi dari kontak musuh, ledakan, dan serangan boss selama dua detik.
Perisai siap lagi 12 detik setelah aktivasi. Perisai tidak menambah nyawa atau membuka jalan melewati entitas.
HUD menampilkan cooldown personal; lingkaran pada pemain menandai perlindungan aktif, termasuk invulnerability
setelah respawn. Pause membekukan durasi dan cooldown. Restart menghapus keduanya.
Pemain harus memilih waktu aktivasi untuk menyelamatkan diri atau melewati area serangan.
Implementasi memakai clock simulasi yang sama pada `Player` dan command `SHIELD` di `GameEngine`.

## Verifikasi

- `make test`: RulesTest, IntegrationTest, TerminalRendererTest, CampaignTest, BonusTest, GuiRenderTest.
- GuiRenderTest memverifikasi semua 31 PNG berasal dari JAR, cache, efek/shield prosedural,
  interpolasi/pause/reset, pemisahan terrain, identitas bomb, snapshot immutable, kontras teks UI,
  serta render pada tiga ukuran. Fixture efek, HUD, dan galeri aset ditulis ke `build/gui/`.
- IntroScreenTest memakai waktu deterministik untuk memeriksa layar hitam, fade background/tombol,
  penolakan klik awal, kontras teks pada PNG, klik menuju menu, dan resize pada tiga ukuran.
- `make gui-smoke`: menjalankan tes di atas lalu membuka jendela native untuk menu, editor, dialog simpan/muat,
  invalid map, undo, apply, pembatalan timpa file/buang perubahan, satu pemain/co-op, callback tombol bersamaan,
  pause saat kehilangan fokus dan pelepasan input, pause/resume, restart, LOSE, WIN, menu, exit.
- `make smoke`: keyboard terminal nyata melalui PTY dan pemulihan terminal.

GUI smoke menyimpan PNG menu, editor, arena, co-op PAUSED, WIN, LOSE pada `build/gui/`.
Layar WIN berasal dari replay command campaign asli dengan seed 17, melalui API engine publik dan clock uji.
Tes input GUI memanggil callback Swing; tes ini tidak membuktikan keyboard ghosting, kompatibilitas OS lain,
atau kenyamanan sesi dua pemain manusia. Tidak ada persentase coverage atau nilai bonus yang diklaim.
PDF dokumentasi lokal sebelum bonus belum diregenerasi; dokumen ini menjelaskan implementasi branch bonus.
