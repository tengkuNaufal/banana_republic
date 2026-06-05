package org.banana_republic.gui.board;

// Mode bangunan yang sedang aktif di papan.

public enum BuildMode {
    NONE,       // tidak ada mode aktif, klik tidak melakukan apa-apa
    PIPE,       // memilih path untuk membangun Pipa Transportasi
    WATCHPOST,  // memilih intersection untuk membangun Pos Pantau
    LAB,        // memilih intersection untuk upgrade Laboratorium
    ROBBER      // memilih petak (tile) tujuan Nimon Ungu setelah dadu 7
}
