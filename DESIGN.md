# Green Garden desktop

Reading this as: game desktop untuk pemain Nangor Blast, bertema taman berbentuk tile.
Dial: ENERGY 2 / RHYTHM 1 / MOTION 1. Motion 1 berlaku pada antarmuka; gerak tile adalah gameplay,
bukan animasi dekoratif, dan dapat dihentikan melalui Pause.

Arena menjadi fokus. HUD dan kontrol berada di atas/bawah agar kedua pemain dapat membaca status tanpa
menutupi jalur. Layout mengikuti rasio 14:10 dan mengecil saat jendela diubah ukurannya.
Menu dan footer memakai alur kiri ke kanan dengan whitespace sebagai pemisah keputusan.

Warna arena: hijau tua #304839 untuk dinding dan batas, krem #F5F3E8 untuk jalan, tan #DAC9A2 untuk block
yang dapat dihancurkan. Amber #F4BD63 menandai bahaya; hijau muda #D7E9C8 menandai pemain.
Simbol objek dan nomor pemain menyediakan informasi yang sama tanpa bergantung pada warna.
Teks arena hitam; teks dinding editor putih. Kontras dihitung oleh GuiRenderTest.

Font UI bawaan Swing menjaga kontrol tetap terbaca dan memiliki focus/disabled/pressed states native.
Arena memakai sans-serif tebal, karena satu simbol per tile harus mudah dipindai saat bergerak.
Motif identitas berupa tile taman dan reinforced block yang sama pada permainan maupun editor.
Tidak ada gambar, logo, atau aset eksternal. Tombol dan dialog memakai komponen Swing standar.
