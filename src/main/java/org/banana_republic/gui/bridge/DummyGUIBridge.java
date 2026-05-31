package org.banana_republic.gui.bridge;

import org.banana_republic.gui.dto.LobbyConfigDTO;
import org.banana_republic.gui.dto.LobbyStateDTO;
import org.banana_republic.gui.dto.PlayerSlotDTO;

import java.util.List;

// Implementasi dummy GUIBridge — mengembalikan fake data.
// Digunakan selama pengembangan GUI sebelum backend siap.
// Swap dengan RealGUIBridge saat integrasi.
public class DummyGUIBridge implements GUIBridge {

    private static final String[] COLORS = {
        "#E84C2A",
        "#2A7FE8",
        "#E8C42A",
        "#2AE87F"
    };
 
    @Override
    public LobbyStateDTO getLobbyState() {
        return new LobbyStateDTO(
            List.of(
                new PlayerSlotDTO(0, "El Presidente", COLORS[0], false, true),
                new PlayerSlotDTO(1, "",              COLORS[1], false, false),
                new PlayerSlotDTO(2, "",              COLORS[2], false, false),
                new PlayerSlotDTO(3, "",              COLORS[3], false, false)
            ),
            false,
            null,
            false,
            null
        );
    }

    @Override
    public void startGame(LobbyConfigDTO config) {
        System.out.println("[DummyGUIBridge] startGame called with "
            + config.players().size() + " players");
    }
}
