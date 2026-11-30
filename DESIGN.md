# Green Garden desktop

Reading this as: game desktop untuk pemain Nangor Blast, bertema taman berbentuk tile.
Dial: ENERGY 2 / RHYTHM 1 / MOTION 1. Motion 1 berlaku pada antarmuka; gerak tile adalah gameplay,
bukan animasi dekoratif, dan dapat dihentikan melalui Pause.

Arena menjadi fokus. HUD dan kontrol berada di atas/bawah agar kedua pemain dapat membaca status tanpa
menutupi jalur. Layout mengikuti rasio 14:10 dan mengecil saat jendela diubah ukurannya.
Menu dan footer memakai alur kiri ke kanan dengan whitespace sebagai pemisah keputusan.

Identitas berasal dari 27 PNG buatan pengguna di assets/: taman berumput, batu berlumut, peti kayu,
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
hover/fokus mengikuti warna caption. Font UI menu/game lainnya tetap mempertahankan setelan sebelumnya.

Intro menampilkan logo.png di atas Mulai Permainan, lalu Keluar di bawahnya. Susunan vertikal
dipusatkan sebagai satu kelompok dengan jarak 20 px dari logo ke Mulai dan 8 px antar tombol.
Kedua tombol berbagi renderer papan, font, ukuran, dan states yang sama; fokus awal tetap pada Mulai.

Saat Mulai dipilih, intro fade-out 0,4 detik ke hitam dan menu fade-in 0,9 detik ke terang.
Lapisan hitam menutupi pergantian card agar tidak terlihat sebagai loncatan adegan; overlay input
dilepas saat fade selesai. Ini transisi tunggal yang diminta pengguna, bukan animasi dekoratif berulang.
