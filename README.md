# Nangor Blast

**Nangor Blast** adalah permainan aksi-strategi bergaya *Bomberman* yang
dikembangkan menggunakan **Java** untuk memenuhi Tugas Besar IF2010
Pemrograman Berorientasi Objek 2026.

Kelompok mengimplementasikan **Map Type B: Blue Resort**, dengan
lingkungan khusus berupa *Water Tile*, *Switch*, dan *Gate*, serta Boss
bernama **Leviathan**. Aplikasi menggunakan antarmuka grafis berbasis
Java Swing sebagai frontend utama, dengan CLI sebagai frontend alternatif.
Map Maker tetap hanya tersedia melalui GUI.

## Daftar Isi

- [Fitur Permainan](#fitur-permainan)
- [Kontrol](#kontrol)
- [Map Type B–Blue Resort](#map-type-b--blue-resort)
- [Map Maker](#map-maker)
- [Teknologi dan Kebutuhan Sistem](#teknologi-dan-kebutuhan-sistem)
- [Cara Menjalankan](#cara-menjalankan)
- [Struktur Proyek](#struktur-proyek)
- [Konsep OOP dan Design Pattern](#konsep-oop-dan-design-pattern)
- [Pembagian Tugas](#pembagian-tugas)
- [Assets](#assets)

## Fitur Permainan

### Fitur wajib

| Kode | Fitur                  | Implementasi                                                                         |
|------|------------------------|--------------------------------------------------------------------------------------|
| F00  | Inisialisasi permainan | Pemuatan dan validasi map, inisialisasi Player, Enemy, Boss, dan timer               |
| F01  | Player                 | Pergerakan, nyawa, respawn, invulnerability, kapasitas bom, dan pengumpulan Power-Up |
| F02  | Bomb                   | Normal Bomb, Pumped Bomb, Remote Bomb, pemilihan jenis bom, dan remote detonation    |
| F03  | Explosion              | Ledakan, jangkauan, damage, penghancuran block, dan chain reaction                   |
| F04  | Block                  | Indestructible Block, Destructible Block, dan Reinforced Block                       |
| F05  | Enemy dan Boss         | Patrol Enemy, Chase Enemy, serta Boss Leviathan dengan beberapa pola serangan        |
| F06  | Power-Up               | Bomb Up, Fire Up, Speed Up, Remote Detonator, dan Heart                              |
| F07  | Map Type B             | Water Tile, Switch, dan Gate pada Blue Resort                                        |
| F08  | Score                  | Perhitungan skor permainan dan bonus akhir                                           |
| F09  | Game Flow              | Main Menu, permainan, Pause, Resume, Restart, Win, dan Lose                          |

### Fitur bonus yang diimplementasikan

| Kode | Fitur                    | Implementasi                                                                                            |
|------|--------------------------|---------------------------------------------------------------------------------------------------------|
| B01  | Graphical User Interface | Antarmuka Java Swing, menu, HUD, tampilan permainan, dan layar status permainan                         |
| B02  | Bomb Kick                | Player dapat menendang bom yang diam; bom meluncur sampai terhalang                                     |
| B03  | Map Maker                | Membuat, memvalidasi, menyimpan, dan memainkan map kustom                                               |
| B05  | Design Pattern           | Penerapan beberapa design pattern pada pengelolaan permainan, bom, input, lingkungan, dan serangan Boss |

## Kontrol

Kontrol berikut tersedia ketika permainan sedang berjalan.

| Tombol                               | Fungsi                                            |
|--------------------------------------|---------------------------------------------------|
| `W`, `A`, `S`, `D` atau tombol panah | Menggerakkan Player                               |
| `B`                                  | Memasang bom sesuai jenis bom yang sedang dipilih |
| `1`                                  | Memilih Normal Bomb                               |
| `2`                                  | Memilih Pumped Bomb                               |
| `3`                                  | Memilih Remote Bomb (memerlukan Remote Detonator) |
| `Q`                                  | Meledakkan Remote Bomb yang masih aktif           |
| `Esc`                                | Pause saat bermain                                 |
| Berjalan ke arah bom yang diam       | Menendang bom (Bomb Kick)                         |

Saat permainan dijeda, tekan `Enter` atau `P` untuk Resume, `R` untuk Restart, atau `M` untuk kembali ke Main Menu. Pada layar Win/Lose, tekan `R` untuk Restart, `M` untuk kembali ke menu, atau `Q` untuk keluar.

Tujuan permainan adalah mengalahkan seluruh Normal Enemy dan Boss
Leviathan, kemudian mencapai Exit.

## Map Type B–Blue Resort

Map bawaan berada di `config/blue_resort.txt`.

- Ukuran map: **14 kolom × 10 baris**.
- Map memiliki Player Spawn, lima Enemy Spawn, Boss Spawn, dan Exit.
- **Water Tile** dapat dilewati Player, tetapi memperlambat pergerakan.
- **Switch** mengubah kondisi Gate.
- **Gate** menghalangi pergerakan ketika tertutup dan dapat terbuka
  melalui Switch.
- Player harus menghindari area serangan Boss yang ditandai sebelum
  serangan mengenai area tersebut.

Map dibaca dari file teks. Setiap karakter merepresentasikan tile,
spawn, atau Power-Up.

### Simbol map

| Simbol | Arti                 |
|--------|----------------------|
| `#`    | Indestructible Block |
| `D`    | Destructible Block   |
| `R`    | Reinforced Block     |
| `.`    | Floor                |
| `W`    | Water                |
| `S`    | Switch               |
| `G`    | Gate tertutup        |
| `g`    | Gate terbuka         |
| `P`    | Player Spawn         |
| `E`    | Normal Enemy Spawn   |
| `B`    | Boss Spawn           |
| `X`    | Exit                 |
| `+`    | Bomb Up              |
| `f`    | Fire Up              |
| `s`    | Speed Up             |
| `r`    | Remote Detonator     |
| `h`    | Heart                |

## Map Maker

Map Maker tetap menggunakan GUI Swing. Dari CLI, pilih opsi `G` untuk membuka GUI, lalu pilih tombol **Map Maker** pada Main Menu. Map Maker juga dapat langsung dibuka dengan menjalankan aplikasi menggunakan argumen `--gui`.

Alur penggunaan:

1.  Pilih tool dari panel tool di sebelah papan map.
2.  Klik sel pada grid untuk menempatkan atau mengganti tile, spawn,
    atau Power-Up.
3.  Tekan **Validate** untuk memeriksa kelayakan map.
4.  Tekan **Save** untuk menyimpan map.
5.  Tekan **Play Map** untuk memvalidasi, menyimpan, lalu memainkan map
    yang dibuat.

Map Maker menggunakan ukuran grid 14 × 10. Map yang disimpan melalui Map
Maker menggunakan lokasi:

``` text
config/custom_map.txt
```

## Teknologi dan Kebutuhan Sistem

- **Bahasa:** Java
- **JDK:** Java 17 atau lebih baru (JDK 21 direkomendasikan)
- **Build tool:** Gradle Wrapper (versi Gradle ditentukan oleh
  `gradle/wrapper/gradle-wrapper.properties`)
- **CLI:** Lanterna 3.1.2 untuk input keyboard dan rendering terminal real-time
- **GUI:** Java Swing (bonus B01)
- **Logging:** SLF4J
- **Audio:** Java Sound API

Pastikan Java sudah terpasang dan perintah `java -version` dapat
dijalankan dari terminal.

## Cara Menjalankan

Jalankan perintah dari direktori utama repository agar path relatif
seperti `config/blue_resort.txt` dapat ditemukan.

### Windows (Command Prompt atau PowerShell)

Perintah berikut juga dapat dijalankan langsung dari **VS Code → Terminal → New Terminal**. Pastikan terminal berada di direktori utama repository.

Build:

``` bat
.\gradlew.bat build
```

Menjalankan aplikasi dalam mode GUI (default):

``` bat
.\gradlew.bat run
```

Menjalankan CLI melalui terminal (frontend alternatif):

``` bat
.\gradlew.bat run --args="--cli"
```

Membersihkan hasil build:

``` bat
.\gradlew.bat clean
```

### Linux / macOS

Build:

``` bash
./gradlew build
```

Menjalankan aplikasi dalam mode GUI (default):

``` bash
./gradlew run
```

Menjalankan CLI melalui terminal (frontend alternatif):

``` bash
./gradlew run --args="--cli"
```

Membersihkan hasil build:

``` bash
./gradlew clean
```

Jika menjalankan di Linux/macOS dan `gradlew` belum memiliki permission
executable, jalankan `bash gradlew run` atau berikan permission dengan
`chmod +x gradlew`.

Saat menjalankan CLI, gunakan terminal interaktif (misalnya VS Code Integrated Terminal), bukan panel Output. Lanterna membaca tombol langsung dari terminal sehingga input tidak memerlukan Enter. Terminal sebaiknya memiliki ukuran minimal 62 kolom × 21 baris.

Gradle Wrapper akan mengunduh distribusi Gradle yang ditentukan pada
konfigurasi wrapper ketika distribusi tersebut belum tersedia di
komputer.

## Struktur Proyek

``` text
K01-I-IF2010-OOP-2026/
├── assets/
│   ├── fonts/                 # Font yang digunakan antarmuka
│   ├── png128/                # Sprite Player, Enemy, Bomb, tile, dan Power-Up
│   ├── soundtrack/sfx/        # Sound effect permainan
│   └── ui/                    # Background dan aset visual antarmuka
├── config/
│   ├── blue_resort.txt        # Map bawaan Blue Resort
│   └── custom_map.txt         # Map hasil penyimpanan Map Maker
├── doc/                       # Dokumentasi proyek
├── gradle/wrapper/            # Konfigurasi Gradle Wrapper
├── src/
│   ├── core/                  # GameManager, GameWorld, game loop, dan score
│   │   └── command/           # Implementasi Command untuk input permainan
│   ├── exception/             # Exception khusus permainan
│   ├── model/
│   │   ├── block/             # Hierarki Block
│   │   ├── bomb/              # Bomb, Explosion, dan BombFactory
│   │   ├── enemy/              # Normal Enemy, Boss, dan pola serangan
│   │   ├── entity/             # Entity, Player, dan interface terkait
│   │   ├── map/                # GameMap, MapLoader, MapEditor, MapSaver, Validator
│   │   ├── powerup/            # Power-Up dan spawner
│   │   └── tile/               # Floor, Water, Switch, Gate, dan Exit
│   ├── util/                   # Position, Direction, dan utilitas gerakan
│   ├── view/                   # GUI Swing, HUD, aset visual, dan audio
│   │   └── cli/                # CLI renderer dan pengendali input terminal
│   └── Main.java               # Entry point aplikasi
├── build.gradle
├── gradlew
├── gradlew.bat
├── Makefile
└── README.md
```

## Konsep OOP dan Design Pattern

Proyek menggunakan abstraksi dan pewarisan pada entitas permainan,
misalnya hierarki `Bomb`, `Enemy`, `Block`, dan `Tile`. Interface
digunakan untuk memisahkan kemampuan atau kontrak perilaku, sedangkan
komponen `core`, `model`, dan `view` memisahkan pengelolaan permainan,
data/perilaku permainan, dan antarmuka.

Beberapa design pattern yang digunakan:

| Pattern   | Contoh implementasi                                                                  | Peran                                                       |
|-----------|--------------------------------------------------------------------------------------|-------------------------------------------------------------|
| Singleton | `GameManager`                                                                        | Menyediakan satu pengelola utama permainan                  |
| Factory   | `BombFactory`, `TileFactory`                                                         | Membuat objek Bomb dan Tile berdasarkan jenis atau simbol   |
| Observer  | `SwitchTile`, `SwitchObserver`, `GateTile`                                           | Menghubungkan aktivasi Switch dengan perubahan kondisi Gate |
| Strategy  | `AttackPattern` dan kelas pola serangan Boss                                         | Memisahkan variasi pola serangan Boss                       |
| Command   | `Command`, `MoveCommand`, `PlaceBombCommand`, `SelectBombCommand`, `DetonateCommand` | Mengemas aksi/input Player sebagai objek perintah           |

Pengelolaan alur permainan dan Boss juga menggunakan state berbasis
enum, antara lain `GameState` dan `BossState`.

### Concurrency

Pengaturan tick permainan menggunakan `ScheduledExecutorService` untuk
task Player, Bomb/Map, dan Enemy. Antarmuka Swing berjalan pada Event
Dispatch Thread (EDT). Pengaksesan dan perubahan state dunia permainan
dikoordinasikan melalui mekanisme sinkronisasi dan locking pada bagian
yang membutuhkannya. Pemuatan audio dilakukan melalui `SwingWorker` agar
proses pemuatan tidak membebani respons antarmuka.

## Pembagian Tugas

| NIM      | Nama                  | Tanggung Jawab                                                                                                                                                                                                                                                                                                                       |
|----------|-----------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 18225027 | Pelangi Putri Sanyoto | Setup repository dan konfigurasi build; `GameMap`, `Grid`, hierarki `Tile` dan `Block`; lingkungan Blue Resort (`WaterTile`, `SwitchTile`, `GateTile`); `MapLoader`, `TileFactory`, dan `MapValidator`; hierarki exception; B02 Bomb Kick; B03 Map Maker termasuk `MapEditor`, `MapSaver`, dan integrasi validasi map; serta integrasi `CliRenderer` |
| 18225033 | Faiq Fadhlul Bahri    | `PatrolEnemy`, `ChaseEnemy`, pathfinding, kerangka Boss, state dan fase Boss, serta Boss Leviathan beserta pola serangannya (`Tail Splash`, `Angler Smash`, `Bubble Attack`, dan `Tsunami`).                                                                                                                                         |
| 18225079 | Grasella              | `Player`, mekanisme pergerakan dan nyawa Player, implementasi jenis Bomb dan Explosion, chain reaction, Power-Up dan Power-Up Spawner; serta pengelolaan UI/visual dan aset grafis permainan, termasuk sprite dan elemen visual antarmuka.                                                                                       |
| 18225091 | Muhammad Orkhan       | `GameManager`, `GameWorld`, `GameState`, game loop, timer, score, dan alur permainan; pengaturan struktur dan integrasi `GuiRenderer` serta input GUI; serta pengaturan dan integrasi sound effect permainan.                                                                                                                    |

Pembagian tugas di atas menjelaskan tanggung jawab utama masing-masing
anggota. Beberapa komponen saling terintegrasi sehingga pengerjaan dan
pengujian dilakukan bersama.

## Assets

Aset proyek disimpan di dalam direktori `assets/`:

- `assets/png128/`: sprite Player, Enemy, Boss, Bomb, tile, Power-Up,
  dan efek.
- `assets/ui/`: background dan logo antarmuka.
- `assets/fonts/`: font antarmuka beserta berkas lisensinya.
- `assets/soundtrack/sfx/`: efek suara langkah, kematian, ledakan,
  pemasangan bom, dan pengambilan Power-Up.

Aset audio dan visual dimuat oleh aplikasi melalui resource/classpath
atau lokasi file sesuai implementasinya. Jalankan aplikasi dari
direktori utama repository agar file konfigurasi map dapat ditemukan.
