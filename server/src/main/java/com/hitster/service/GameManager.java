package com.hitster.service;

import com.hitster.controller.NotFoundException;
import com.hitster.dto.game.GuessSongRequestDTO;
import com.hitster.dto.game.PlaceSongRequestDTO;
import com.hitster.engine.GameEngine;
import com.hitster.model.GameSession;
import com.hitster.model.Player;
import com.hitster.model.Room;
import com.hitster.model.Song;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Manages active gameplay sessions and acts as the bridge between
 * the REST controllers and the core game logic engine.
 * This service keeps active games in memory and handles persisting their
 * final results to the database once a match concludes.
 */
@Service
public class GameManager {

    private final Map<String, GameSession> activeGames = new HashMap<String, GameSession>();

    private final Set<String> savedFinishedGames = new HashSet<String>();

    private final GameEngine gameEngine = new GameEngine();

    /**
     * Bootstraps a new game session for a fully populated lobby room.
     * 
     * @param room      The lobby room containing the two matched players
     * @param songsPool The shuffled deck of songs for this match
     * @return The newly created and started game session
     */
    public GameSession startGameForRoom(Room room, List<Song> songsPool) {
        if (room == null) {
            throw new IllegalArgumentException("Room cannot be null.");
        }

        if (!room.isFull()) {
            throw new IllegalStateException("Cannot start game: room is not full.");
        }

        Player player1 = room.getPlayer1();
        Player player2 = room.getPlayer2();

        String gameId = UUID.randomUUID().toString();

        GameSession session = new GameSession(
                gameId,
                player1,
                player2,
                songsPool);

        gameEngine.startGame(session);
        room.startGame(session);
        activeGames.put(gameId, session);

        return session;
    }

    /**
     * Retrieves an active game by its ID.
     * Crucially, this also prompts the game engine to fast-forward the state
     * if any turn timers have expired since the last time the game was checked.
     * 
     * @param gameId The unique identifier of the game
     * @return The current game session, or null if it doesn't exist
     */
    public GameSession getGameById(String gameId) {
        GameSession session = activeGames.get(gameId);

        if (session != null) {

            gameEngine.advanceIfNeeded(session);
            saveIfFinished(session);
        }

        return session;
    }

    /**
     * Processes a player's request to place a song on the timeline.
     */
    public GameSession placeSong(String gameId, String playerId, PlaceSongRequestDTO request) {
        GameSession session = getRequiredGame(gameId);

        if (request == null) {
            throw new IllegalArgumentException("Request body is required.");
        }

        gameEngine.placeSong(
                session,
                playerId,
                request.indexPosition(),
                request.songId());

        saveIfFinished(session);
        return session;
    }

    /**
     * Processes a player's guess for the artist and title of the current song.
     */
    public GameSession guessSong(String gameId, String playerId, GuessSongRequestDTO request) {
        GameSession session = getRequiredGame(gameId);

        if (request == null) {
            throw new IllegalArgumentException("Request body is required.");
        }

        gameEngine.submitGuess(
                session,
                playerId,
                request.artist(),
                request.title());

        saveIfFinished(session);
        return session;
    }

    /**
     * Processes a player's attempt to steal a card during the challenge window.
     */
    public GameSession challengeLastTurn(String gameId, String challengerId, Integer suggestedIndex) {
        GameSession session = getRequiredGame(gameId);

        Player challenger = session.getPlayerById(challengerId);

        if (challenger == null) {
            throw new NotFoundException("Player not found: " + challengerId);
        }

        gameEngine.challengeLastTurn(session, challenger, suggestedIndex);

        saveIfFinished(session);
        return session;
    }

    /**
     * Explicitly skips the challenge window, allowing the game to immediately
     * proceed to the next turn.
     */
    public GameSession skipChallengeWindow(String gameId) {
        GameSession session = getRequiredGame(gameId);

        gameEngine.skipChallengeWindow(session);

        saveIfFinished(session);
        return session;
    }

    /**
     * Handles a player intentionally forfeiting the match.
     */
    public GameSession quitGame(String gameId, String playerId) {
        GameSession session = getRequiredGame(gameId);

        Player quitter = session.getPlayerById(playerId);

        if (quitter == null) {
            throw new NotFoundException("Player not found: " + playerId);
        }

        gameEngine.finishByForfeit(session, quitter);

        saveIfFinished(session);
        return session;
    }

    /**
     * Fetches a game and throws a standard 404 exception if it's missing.
     * Prevents repetitive null-checking across the action methods.
     */
    private GameSession getRequiredGame(String gameId) {
        GameSession session = activeGames.get(gameId);

        if (session == null) {
            throw new NotFoundException("Game not found: " + gameId);
        }

        gameEngine.advanceIfNeeded(session);
        saveIfFinished(session);

        return session;
    }

    /**
     * Checks if the game has concluded and writes the final results to the
     * database.
     * Uses a tracking set to guarantee we only persist the game exactly once,
     * even if multiple endpoints trigger this check simultaneously.
     */
    private void saveIfFinished(GameSession session) {
        if (session == null || !session.isFinished()) {
            return;
        }

        if (savedFinishedGames.contains(session.getId())) {
            return;
        }

        Long player1Id = parseLongOrNull(session.getPlayer1().getId());
        Long player2Id = parseLongOrNull(session.getPlayer2().getId());

        if (player1Id == null || player2Id == null) {
            return;
        }

        Long winnerId = session.getWinner() != null
                ? parseLongOrNull(session.getWinner().getId())
                : null;

        DatabaseService.recordGameResult(
                player1Id,
                player2Id,
                winnerId,
                session.getPlayer1().getScore(),
                session.getPlayer2().getScore());

        savedFinishedGames.add(session.getId());
    }

    private Long parseLongOrNull(String value) {
        try {
            return value == null ? null : Long.parseLong(value);
        } catch (Exception e) {
            return null;
        }
    }
}