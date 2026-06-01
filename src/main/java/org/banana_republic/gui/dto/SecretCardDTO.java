package org.banana_republic.gui.dto;

// RESPONSE (backend → GUI) — satu Kartu Temuan/Spesial tersembunyi yang diungkap
// pada popup Victory Declaration.
// title            : nama kartu dalam bahasa game, mis. "Kartu Penjaga".
// subtitle         : nama kartu dalam istilah aslinya, mis. "Knight Card".
// cardType         : "KNIGHT", "PROGRESS", atau "VICTORY_POINT" — penentu ikon & warna chip.
// victoryPointValue: poin yang disumbang kartu ini (0 jika tidak menyumbang VP langsung).
public record SecretCardDTO(
    String title,
    String subtitle,
    String cardType,
    int    victoryPointValue
) {}
