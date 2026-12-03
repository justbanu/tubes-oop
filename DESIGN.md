# Green Garden desktop

Reading this as: game desktop untuk pemain Nangor Blast, bertema taman berbentuk tile.
Gameplay diperbarui sesuai permintaan pengguna: arena, HUD, dan legenda mengadaptasi Java2D prosedural
dari justbanu/ngnorblast commit 0018189. Ketentuan PNG arena di bawah adalah catatan desain sebelumnya;
intro/menu beserta font/transisi tetap dipertahankan.
Map Maker memakai renderer tile prosedural gameplay untuk grid dan palet, dengan lantai di bawah
objek dan variasi terrain sesuai koordinat. Preview statis agar pemilihan tile tidak terganggu animasi.
Layout editor, keyboard, nama aksesibel, validasi, undo, dan format map tetap dipertahankan.
Gameplay: ENERGY 2 / RHYTHM 1 / MOTION 2. Interpolasi memperjelas gerak antar-tile; partikel, flash,
dan getaran singkat menandai ledakan/damage. Pause membekukan semuanya. Tidak ada timer tambahan.
Panel cokelat kayu, teks krem, font Pixelify Sans, rumput zaitun, batu krem berlumut,
dan Draco terakota menyatukan gameplay dengan intro/menu kebun. HUD ringkas mengikuti referensi
pengguna: potret/nyawa/selector bomb pemain kiri-kanan, timer tengah, tombol Menu di pojok.
Tujuan/kontrol/legenda ditampilkan di footer sebagai pengingat; kontrol P2 hanya muncul saat co-op.
HUD pemain tanpa panel kotak: potret/nyawa di kiri dengan selector bomb di sampingnya,
Api/Speed 18 pt dan status perisai/remote 16 pt di bawahnya. Footer memakai Pixelify Sans 17 pt.
Kelompok Player 2 diikat ke sisi kanan area pemain, di sebelah tombol Menu; Player 1 tetap di kiri.
Baris skor/Draco/pesan diratakan ke kanan bawah jendela, di bawah legenda, dengan Pixelify Sans 18 pt.
Pause menampilkan panel tengah cokelat
dengan empat tombol kayu (Lanjut, Ulangi, Cara Bermain, Menu Awal) di atas arena redup.
Panel jeda memakai menu-settings-panel.png; tombol memakai intro-button.png dan
menu-button-hover.png yang sudah ada. Judul diberi padding atas 16 px agar sedikit lebih rendah.
Caption tetap Pixelify Sans, fokus/hover berupa
underline/penunjuk, pressed turun 2 px, disabled diredupkan. Tidak ada PNG baru.
Semua kontrol adalah tombol Swing dengan font Pixelify Sans. Lanjut kembali ke arena;
WIN/LOSE memakai panel sama dengan Lanjut dinonaktifkan dan Ulangi tersedia.
Merah untuk damage/nyawa boss,
emas untuk skor/status rentan, biru/cyan untuk identitas pemain dengan nomor 1/2.
Gradient pada sprite memberi volume, glow menandai bahaya/item, bentuk membedakan objek.
Optimasi View mempertahankan desain: terrain statis dicache pada resolusi tampilan, objek
beranimasi terpisah, HUD hanya berubah mengikuti nilai terlihat. Partikel dekoratif ledakan
dipusatkan pada bomb; seluruh tile api tetap terlihat. Pause/WIN/LOSE tidak dirender berulang
oleh timer, tetapi repaint akibat resize/expose tetap bekerja melalui Swing.
Dial: ENERGY 2 / RHYTHM 1 / MOTION 1. Motion 1 berlaku pada antarmuka; gerak tile adalah gameplay,
bukan animasi dekoratif, dan dapat dihentikan melalui Pause.

Arena menjadi fokus. HUD dan kontrol berada di atas/bawah agar kedua pemain dapat membaca status tanpa
menutupi jalur. Layout mengikuti rasio 14:10 dan mengecil saat jendela diubah ukurannya.
Menu dan footer memakai alur kiri ke kanan dengan whitespace sebagai pemisah keputusan.

Identitas berasal dari 31 PNG buatan pengguna di assets/: taman berumput, batu berlumut, peti kayu,
penjelajah chibi, jamur enemy, naga Draco, dan efek pixel art. Menu memakai background gerbang kebun
serta logo pengguna. Background diisi dengan rasio terjaga dan diikat ke sisi kanan agar Draco tetap terlihat.
Logo dan panel kontrol ditempatkan di kiri agar tidak menutupi naga pada background.

Warna kontrol: hijau hutan #27513B, kertas krem #FFF4D7, teks #253629. Tombol Main menjadi aksi primer
berwarna hijau. Teks selalu berada pada panel opaque, bukan di atas detail gambar.
Sprite dan nomor pemain membedakan entitas melalui bentuk, bukan hanya warna. Legenda grafis dan
tooltip/nama sel editor tetap tersedia. Kontras teks UI dihitung oleh GuiRenderTest.

Font sans-serif Swing dipertahankan agar teks kecil HUD terbaca. Tombol menggunakan JButton dengan
warna taman serta indikator fokus, hover, pressed, disabled. Dialog dan checkbox tetap memakai
perilaku native. Motif tile taman dan reinforced block dipakai ulang pada permainan dan editor.
Semua gambar berasal dari PNG yang disediakan pengguna; tidak ada aset baru yang dihasilkan.
PNG dipangkas/disesuaikan dalam memori tanpa mengubah sumber; tidak ada animasi dekoratif tambahan.

Intro yang diminta pengguna memakai ENERGY 1 / RHYTHM 1 / MOTION 2: fade tunggal 1,5 detik,
bukan animasi berulang. Background kebun malam tetap gelap; radial darkening di pusat menjaga fokus
pada susunan logo dan tombol kayu. Teks krem diletakkan pada bagian tengah papan gelap yang opaque; bagian luar PNG
tetap transparan tanpa panel persegi. Hover/fokus ditandai underline dan penunjuk; pressed menggeser
tombol dua pixel. Setelah klik/Enter, pengguna melihat menu yang sudah ada. Tidak ada redesign menu
atau aset baru yang dihasilkan pada perubahan ini.

Papan intro diperbarui oleh pengguna menjadi kayu lebih gelap. Caption kini memakai Pixelify Sans
Regular 28 pt dari file lokal, tanpa bold sintetis, dengan warna krem #FFF4D7. Typeface pixel ini
menyamakan karakter tulisan dengan ilustrasi pixel art. Kontras diukur pada area PNG di bawah teks;
Hover/fokus memakai caption putih; font menu memakai Pixelify Sans, sedangkan font HUD/game tetap.

Menu memakai empat tombol kayu vertikal dengan ukuran 360x80 px dan logo 360x144 px di atasnya.
Papan pengaturan 360x220 px menampung map aktif, Reset, co-op, dan Bomb Kick di bawah tombol.
Layout ini mengganti panel krem besar dan menjaga gerbang/Draco pada sisi kanan tetap terlihat.
Checkbox PNG memberi status berbentuk centang selain perubahan warna. Kembali mengulang intro;
Keluar tetap berada pada intro. Tidak ada aset baru yang dihasilkan dari luar file pengguna.

Intro menampilkan logo.png di atas Mulai Permainan, lalu Keluar di bawahnya. Susunan vertikal
dipusatkan sebagai satu kelompok dengan jarak 20 px dari logo ke Mulai dan 8 px antar tombol.
Kedua tombol berbagi renderer papan, font, ukuran, dan states yang sama; fokus awal tetap pada Mulai.

Saat Mulai dipilih, intro fade-out 0,4 detik ke hitam dan menu fade-in 0,9 detik ke terang.
Lapisan hitam menutupi pergantian card agar tidak terlihat sebagai loncatan adegan; overlay input
dilepas saat fade selesai. Ini transisi tunggal yang diminta pengguna, bukan animasi dekoratif berulang.
