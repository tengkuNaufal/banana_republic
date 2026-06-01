package org.banana_republic.gui.dto;

// RESPONSE (backend → GUI) — satu baris rincian poin pada layar Game Result.
// Setiap kolom menyimpan JUMLAH sumber poin; pengali VP-nya konstan aturan game
// (Pos Pantau: 1 VP, Laboratorium: 2 VP, Kartu Spesial: 2 VP, Poin Rahasia: 1 VP).
// totalPoints disediakan backend agar GUI tidak perlu menghitung sendiri.
// name             : nama pemain.
// color            : hex color string, mis. "#E84C2A".
// watchPostCount   : jumlah Pos Pantau yang berdiri.
// labCount         : jumlah Laboratorium.
// specialCardCount : jumlah Kartu Spesial (Longest Road / Largest Army).
// secretPointCount : jumlah Kartu Poin Prestasi Rahasia.
// totalPoints      : total Poin Prestasi akhir pemain ini.
// isWinner         : true jika pemain ini pemenangnya.
public record PlayerResultDTO(
    String  name,
    String  color,
    int     watchPostCount,
    int     labCount,
    int     specialCardCount,
    int     secretPointCount,
    int     totalPoints,
    boolean isWinner
) {}
