# Nangor Blast — IF2010 Pemrograman Berorientasi Objek 2026

**Nangor Blast** adalah permainan aksi strategi bergaya *Bomberman* yang dikembangkan menggunakan bahasa pemrograman **Java** dengan menerapkan konsep Pemrograman Berorientasi Objek (OOP), *Design Pattern*, *SOLID Principles*, dan *Concurrency*. 

Pada proyek ini, kelompok kami mengimplementasikan **Map Type B: Blue Resort** dengan mekanisme lingkungan khusus berupa **Water Tile**, **Switch**, dan **Gate**, serta Boss utama **Leviathan**.

---

## Struktur Direktori

```text
K01-I-IF2010-OOP-2026/
├── src/                  
├── config/               
│   └── BlueResort.txt
├── doc/                  
├── build.gradle          
├── Makefile              
└── README.md             
```

---

## Kebutuhan Sistem

- **Java Development Kit (JDK):** Versi 17 atau lebih baru (disarankan JDK 21)
- **Build Tool:** Gradle (menggunakan Gradle Wrapper yang tersedia di repository)
- **GUI Framework:** Java Swing (bawaan JDK)
- **Logging:** SLF4J (`slf4j-api` & `slf4j-simple`)

---

## Cara Kompilasi dan Menjalankan Program

Pastikan terminal berada di direktori utama (*root*) repository, lalu jalankan perintah berikut menggunakan `make`:

1. **Kompilasi dan Build Program:**
   ```bash
   make build
   ```
2. **Menjalankan Aplikasi GUI:**
   ```bash
   make run
   ```
3. **Membersihkan Hasil Build:**
   ```bash
   make clean
   ```

*(Alternatif tanpa `make`: jalankan `./gradlew build`, `./gradlew run`, atau `./gradlew clean` di Linux/macOS, serta `gradlew.bat build` / `gradlew.bat run` di Windows.)*

---

## Pembagian Tugas Kelompok

| NIM | Nama | Tugas |
| :--- | :--- | :--- |
| `18225027` | `Pelangi Putri Sanyoto` | **Map, Environment & Infra:** Setup repository, Gradle, `Makefile`, `README.md`, konfigurasi `config/BlueResort.txt`, dan logging SLF4J; merancang Diagram 4 & 5 serta dokumen pembagian tugas; mengimplementasikan `GameMap`, `Grid<T>`, hierarki `Tile` & `Block`, mekanisme lingkungan Blue Resort (`WaterTile`, `SwitchTile`, `GateTile` dengan tunda penutupan), `MapLoader`, `TileFactory`, `MapValidator` (validasi dimensi, spawn, dan keterjangkauan BFS), serta hierarki `GameException`. |
| `18225033` | `Faiq Fadhlul Bahri` | **Enemy & Boss Leviathan:** Merancang Diagram 3 (state Boss dan rute patroli 5 Normal Enemy); mengimplementasikan `PatrolEnemy`, `ChaseEnemy` (deteksi jarak 3 tile dan pathfinding BFS via `Pathfinder`), kerangka `Boss` (sistem fase, warning `!` 1 detik, cooldown 5 detik, kondisi rentan 4 detik, aturan tidak mengulang serangan sama), serta Boss **Leviathan** dengan 4 pola serangan (`TailSplash`, `AnglerSmash`, `BubbleAttack` + projectile `Bubble`, dan `Tsunami`). |
| `18225079` | `Grasella` | **Player, Bomb, Explosion & Power-Up:** Merancang Diagram 2 dan aturan penyebaran ledakan; mengimplementasikan `Player` (pergerakan, kecepatan efektif di `WaterTile`, sistem nyawa, respawn, dan invulnerability 1,5 detik), 3 jenis bom (`NormalBomb`, `PumpedBomb`, `RemoteBomb` beserta `BombFactory`), aksi remote detonate, `Explosion` & `ExplosionHandler` (chain reaction terbatas), serta `PowerUp` & `PowerUpSpawner` (peluang drop 30% dan jaminan drop `Remote Detonator`). |
| `18225091` | `Muhammad Orkhan` | **Core, Game Flow & GUI:** Merancang Diagram 1 (arsitektur thread & locking) dan menggabungkan seluruh Class Diagram; mengimplementasikan `GameManager` (Singleton), `GameWorld`, `GameState`, multithreading (`GameLoop`, `EnemyLoop`, `BombMapLoop`, `GameTimer`), `ScoreManager`, alur Menu Utama, *How to Play*, Pause/Restart/Game Over, serta antarmuka **GUI** (`GuiRenderer` dan penanganan input keyboard GUI berbasis `Command`). |

---

## Daftar Fitur dan Status Pengerjaan

### Fitur Wajib
- [ ] **F00** — Inisialisasi Permainan & Validasi Map
- [ ] **F01** — Player (Pergerakan, Nyawa, Respawn, Interaksi Bomb)
- [ ] **F02** — Bomb (Normal Bomb, Pumped Bomb, Remote Bomb)
- [ ] **F03** — Explosion & Chain Reaction
- [ ] **F04** — Block (Indestructible Block & Destructible Block)
- [ ] **F05** — Enemy (Patrol Enemy, Chase Enemy, & Boss Leviathan)
- [ ] **F06** — Power-Up (Bomb Up, Fire Up, Speed Up, Remote Detonator, Heart)
- [ ] **F07** — Map Type B: Blue Resort (Water Tile, Switch, Gate)
- [ ] **F08** — Score & Perhitungan Bonus Akhir
- [ ] **F09** — Game Flow (Main Menu, Game Loop Paralel, Pause, Game Over)

### Fitur Bonus
- [ ] **B01** — Graphical User Interface (GUI)
- [ ] **B05** — Implementasi Design Pattern (Singleton, Strategy, Observer, Factory, Command, State)