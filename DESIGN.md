# Green Garden desktop

Reading this as: game desktop untuk pemain Nangor Blast, bertema taman berbentuk tile.
Dial: ENERGY 2 / RHYTHM 1 / MOTION 1. Motion 1 berlaku pada antarmuka; gerak tile adalah gameplay,
bukan animasi dekoratif, dan dapat dihentikan melalui Pause.

Arena menjadi fokus. HUD dan kontrol berada di atas/bawah agar kedua pemain dapat membaca status tanpa
menutupi jalur. Layout mengikuti rasio 14:10 dan mengecil saat jendela diubah ukurannya.
Menu dan footer memakai alur kiri ke kanan dengan whitespace sebagai pemisah keputusan.

Identitas berasal dari 25 PNG buatan pengguna di assets/: taman berumput, batu berlumut, peti kayu,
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
