package org.banana_republic.gui.bridge;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.banana_republic.gui.dto.DiscardStateDTO;
import org.banana_republic.gui.dto.BotTradeOfferDTO;
import org.banana_republic.gui.dto.ExperimentCardDTO;
import org.banana_republic.gui.dto.GameResultDTO;
import org.banana_republic.gui.dto.GameStateDTO;
import org.banana_republic.gui.dto.LobbyConfigDTO;
import org.banana_republic.gui.dto.LobbyStateDTO;
import org.banana_republic.gui.dto.PluginStatusDTO;
import org.banana_republic.gui.dto.StealTargetDTO;
import org.banana_republic.gui.dto.TradeOfferDTO;
import org.banana_republic.gui.dto.TradeResponseDTO;
import org.banana_republic.gui.dto.TradeStateDTO;
import org.banana_republic.gui.dto.TurnTransitionDTO;
import org.banana_republic.gui.dto.VictoryDeclarationDTO;

public interface GUIBridge {

    LobbyStateDTO getLobbyState();

    void startGame(LobbyConfigDTO config);

    GameStateDTO getGameState();

    String getTurnPhase();

    int getRemainingTimerSeconds();
    void pauseTimer();
    void resumeTimer();

    int rollDice(int d1, int d2);

    int rollDice();

    void endTurn();

    boolean isCurrentPlayerBot();

    void runBotSetupPlacement();

    void runBotTurn();

    Set<Integer> getValidPipePaths();

    Set<Integer> getValidWatchPostIntersections();

    Set<Integer> getValidLabIntersections();

    void buildPipe(int pathIndex);

    void buildWatchPost(int intersectionIndex);

    void buildLab(int intersectionIndex);


    List<ExperimentCardDTO> getExperimentCards();

    void playExperimentCard(int handIndex);

    String beginExperimentCard(int handIndex);

    void cancelExperimentCard();

    void setKnightTargetTile(int coordX, int coordY);

    Set<Integer> getRoadBuildingValidPaths();

    int addRoadBuildingPath(int pathIndex);

    void buyExperimentCard();

    Map<String, Integer> getBankResources();

    DiscardStateDTO getDiscardState();

    void discardResources(Map<String, Integer> selectedResources);

    void moveRobber(int coordX, int coordY);

    List<StealTargetDTO> getStealTargets();

    void stealResourceFrom(int targetPlayerIndex);

    TurnTransitionDTO getTurnTransition();

    TradeStateDTO getTradeState();

    boolean submitTrade(TradeOfferDTO offer);

    boolean checkEligibility(String targetPlayerName, TradeOfferDTO offer);

    boolean respondToOffer(TradeResponseDTO response);

    BotTradeOfferDTO getPendingBotTradeOffer();

    boolean respondToBotTradeOffer(boolean accepted);

    boolean respondToBotTradeCounter(TradeOfferDTO counterFromHuman);

    void continueBotTurn();

    List<PluginStatusDTO> getLoadedPlugins();

    PluginStatusDTO loadExperimentCardPlugin(String jarPath);

    String saveCurrentGame(String filePath);

    String loadSavedGame(String filePath);

    VictoryDeclarationDTO getVictoryDeclaration();

    void declareVictory();

    GameResultDTO getGameResult();
}