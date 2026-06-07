# Banana Republic

Banana Republic adalah game board berbasis JavaFX yang terinspirasi dari mekanik resource management, pembangunan jalur, pembangunan pos, perdagangan, kartu eksperimen, dan pencurian resource saat Nimon Ungu aktif. Project ini dibuat untuk Tugas Besar 2 IF2010/OOP. Aplikasi memiliki backend game engine, model board, sistem resource, sistem skor, save/load JSON, plugin kartu eksperimen, dan GUI JavaFX.

<img width="900" height="600" alt="Color Blocke (1)" src="https://github.com/user-attachments/assets/7a6a5b94-dc36-44ef-b011-2593b3366702" />


## Fitur Utama

- Lobby untuk mengatur jumlah pemain, nama pemain, dan warna pemain.
- Render board hex dengan terrain, token angka, harbor, intersection, path, bangunan, dan Nimon Ungu.
- Giliran pemain dengan fase `ROLL_DICE`, `DISCARD`, `ROBBER_MOVE`, `TRADE_BUILD`, dan `GAME_OVER`.
- Lempar dadu manual maupun acak.
- Produksi resource berdasarkan token tile.
- Pembangunan:
  - Pipa Transportasi.
  - Pos Pantau.
  - Upgrade ke Laboratorium.
- Domestic trade antar pemain.
- Maritime trade melalui harbor.
- Kartu Eksperimen/Development Card.
- Discard resource saat total dadu 7.
- Pemindahan Nimon Ungu dan pencurian resource.
- Save/load game dalam format JSON.
- Plugin loader untuk kartu eksperimen tambahan.
- Tampilan hasil akhir permainan.

## Teknologi

- Java 21
- JavaFX 21.0.2
- Maven
- Gson
- JUnit 5
- TestFX/Monocle untuk pengujian headless

## Struktur Project

```text
src/main/java/org/banana_republic
|-- App.java                         # Entry point JavaFX
|-- board/                           # Board, tile, path, intersection, harbor
|-- board/building/                  # WatchPost, Laboratorium, TransportPipe
|-- board/map/                       # Generator map standard
|-- card/                            # Kartu eksperimen/development card
|-- core/                            # GameEngine, GameStorage, turn manager
|-- core/action/                     # Placement dan trade manager
|-- core/external/                   # Save/load dan plugin loader
|-- core/resource/                   # Resource dan score manager
|-- gui/                             # GUI JavaFX
|   |-- board/                       # Canvas board
|   |-- bridge/                      # Kontrak GUI-backend
|   |-- controller/                  # Controller tiap scene/dialog
|   |-- dto/                         # Data transfer object GUI
|   `-- scene/                       # Scene manager/factory
|-- player/                          # Player dan inventory
|-- resource/                        # ResourceType, bank, bundle
`-- utils/                           # Exception/utilitas
```

Resource GUI berada di:

```text
src/main/resources
|-- assets/
|   |-- fonts/
|   |-- images/
|   `-- video/
`-- css/
```

## Prasyarat

Pastikan sudah terpasang:

- JDK 21 atau lebih baru.
- Apache Maven.

JavaFX sudah dideklarasikan sebagai dependency Maven, jadi tidak perlu mengunduh JavaFX SDK secara manual untuk menjalankan lewat Maven.

## Cara Menjalankan

Jalankan aplikasi dengan JavaFX Maven Plugin:

```bash
mvn javafx:run
```

Atau build project:

```bash
mvn package
```

File hasil build akan tersedia di folder `target/`.

## Cara Menjalankan Test

```bash
mvn test
```


## Menjalankan di Linux menggunakan Makefile
### Prasyarat Linux

- JDK 21 atau lebih baru.
- Apache Maven.
- `make`, `curl`, dan `unzip`.
- **FFmpeg/libav** untuk audio (BGM & SFX). Tanpa ini akan muncul
  `Could not create player!` dan suara tidak terdengar:

  ```bash
  sudo apt update && sudo apt install -y ffmpeg
  ```

### Build dan Run via makefile

```bash
# Build JAR (otomatis unduh JavaFX SDK ke ./javafx-sdk-<versi>)
make build

# Jalankan aplikasi
make run

# Build sekaligus jalankan
make all
```

## Cara Bermain Singkat

1. Jalankan aplikasi.
2. Masuk ke lobby dan isi nama pemain.
3. Klik `START GAME`.
4. Pada giliran pemain aktif, lakukan roll dice.
5. Jika hasil dadu menghasilkan resource, pemain mendapat resource sesuai bangunan yang berada di sekitar tile token tersebut.
6. Pada fase build/trade, pemain dapat:
   - membangun pipa,
   - membangun Pos Pantau,
   - upgrade ke Laboratorium,
   - melakukan trade,
   - memainkan kartu eksperimen,
   - menyimpan game.
7. Jika total dadu adalah 7:
   - pemain yang melebihi batas kartu harus discard,
   - Nimon Ungu dipindahkan,
   - pemain aktif dapat mencuri resource dari target valid.
8. Pemain menang saat mencapai poin kemenangan sesuai aturan game.

## Save dan Load

Game dapat disimpan ke file JSON melalui tombol save di GUI. Loader membaca kembali state board, pemain, resource, turn, deck, harbor, dan plugin metadata yang tersimpan.

Komponen terkait:

- `SaveManager`
- `GameLoader`
- `GameStorage`
- `GameEngine`

## Plugin

Project menyediakan mekanisme untuk memuat plugin kartu eksperimen dari file `.jar`.

Komponen terkait:

- `PluginLoader`
- `ExperimentCard`
- `SettingsPluginsDialogController`

Plugin kartu harus menyediakan implementasi `ExperimentCard` agar dapat dikenali oleh loader.

## Catatan Developer

- GUI berkomunikasi dengan backend melalui interface `GUIBridge`.
- DTO di package `gui.dto` menjadi batas data antara controller GUI dan backend.
- Board dirender menggunakan `BoardCanvas`, bukan banyak node JavaFX, agar render lebih ringan.
- Map default didefinisikan di `StandardMapGenerator`.
- Logic utama game berada di `GameEngine`.

## Troubleshooting

Jika `mvn clean` gagal menghapus file video di `target/classes/assets/video/splash.mp4`, kemungkinan aplikasi JavaFX masih berjalan dan mengunci file tersebut. Tutup proses aplikasi, lalu jalankan ulang:

```bash
mvn clean test
```

Jika JavaFX gagal render di beberapa environment, coba jalankan dengan software rendering:

```bash
mvn javafx:run -Dprism.order=sw
```
