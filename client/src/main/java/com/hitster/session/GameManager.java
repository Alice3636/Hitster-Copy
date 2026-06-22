package com.hitster.session;

import com.hitster.dto.game.GamePhase;
import com.hitster.dto.game.GameStateDTO;
import com.hitster.dto.game.PlayerGameStateDTO;

/* Keeps the active game id and latest game state. */
public class GameManager {

    private static GameManager instance;

    private String currentGameId;
    private GameStateDTO currentGameState;

    /* Keeps game manager creation inside the singleton. */
    private GameManager() {
    }

    /* Returns the shared game manager. */
    public static synchronized GameManager getInstance() {
        if (instance == null) {
            instance = new GameManager();
        }
        return instance;
    }

    /* Starts tracking a new game. */
    public void startGame(String newGameId) {
        this.currentGameId = newGameId;
        this.currentGameState = null;
    }

    /* Stores the latest game state from the server. */
    public void updateGameState(GameStateDTO newState) {
        this.currentGameState = newState;
    }

    /* Returns the active game id. */
    public String getGameId() {
        return currentGameId;
    }

    /* Returns the cached game state. */
    public GameStateDTO getCurrentGameState() {
        return currentGameState;
    }

    /* Returns the current game phase. */
    public GamePhase getPhase() {
        return currentGameState != null ? currentGameState.phase() : null;
    }

    /* Finds this user's player state. */
    public PlayerGameStateDTO getMe() {
        if (currentGameState == null || currentGameState.players() == null) {
            return null;
        }

        Long myId = UserSession.getInstance().getUserId();
        if (myId == null)
            return null;

        return currentGameState.players()
                .stream()
                .filter(player -> myId.equals(player.playerId()))
                .findFirst()
                .orElse(null);
    }

    /* Finds the opponent's player state. */
    public PlayerGameStateDTO getOpponent() {
        if (currentGameState == null || currentGameState.players() == null) {
            return null;
        }

        Long myId = UserSession.getInstance().getUserId();
        if (myId == null)
            return null;

        return currentGameState.players()
                .stream()
                .filter(player -> !myId.equals(player.playerId()))
                .findFirst()
                .orElse(null);
    }

    /* Clears the active game data. */
    public void endGame() {
        this.currentGameId = null;
        this.currentGameState = null;
    }
}
