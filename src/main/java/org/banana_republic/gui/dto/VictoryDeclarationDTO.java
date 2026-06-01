package org.banana_republic.gui.dto;

import java.util.List;

// RESPONSE (backend → GUI) — data popup "Declare Victory?".
// Muncul saat pemain aktif mencapai total Poin Prestasi >= 10 dan memegang
// Kartu Temuan/Spesial tersembunyi yang perlu diungkap untuk menang.
// playerName        : nama pemain yang mendeklarasikan kemenangan.
// totalVictoryPoints: total poin (publik + rahasia), mis. 10.
// publicPoints      : poin yang sudah terlihat lawan (Pos Pantau, Lab, Kartu Spesial).
// secretCardPoints  : poin dari Kartu Poin Prestasi Rahasia yang belum terungkap.
// secretCards       : daftar kartu tersembunyi yang akan diperlihatkan ke semua pemain.
public record VictoryDeclarationDTO(
    String              playerName,
    int                 totalVictoryPoints,
    int                 publicPoints,
    int                 secretCardPoints,
    List<SecretCardDTO> secretCards
) {}
