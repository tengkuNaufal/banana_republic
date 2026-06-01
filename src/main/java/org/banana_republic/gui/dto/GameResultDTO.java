package org.banana_republic.gui.dto;

import java.util.List;

// RESPONSE (backend → GUI) — seluruh data layar Game Result (akhir permainan).
// winnerName          : nama pemain pemenang (untuk judul "X has founded the Banana Republic!").
// totalPlayTimeSeconds: total durasi permainan dalam detik (diformat HH:MM:SS oleh GUI).
// results             : rincian poin tiap pemain, diurutkan dari total tertinggi.
public record GameResultDTO(
    String                winnerName,
    int                   totalPlayTimeSeconds,
    List<PlayerResultDTO> results
) {}
