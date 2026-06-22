package com.hitster.mapper;

import com.hitster.dto.game.CardDTO;
import com.hitster.dto.game.ChallengeStateDTO;
import com.hitster.dto.game.CurrentSongDTO;
import com.hitster.dto.game.GamePhase;
import com.hitster.dto.game.GameStateDTO;
import com.hitster.dto.game.PlayerGameStateDTO;
import com.hitster.model.GameSession;
import com.hitster.model.Player;
import com.hitster.model.Song;
import com.hitster.model.SongCard;

import java.util.ArrayList;
import java.util.List;

/**
 * Utility class responsible for translating backend domain models (like
 * GameSession)
 * into lightweight Data Transfer Objects (DTOs).
 * This ensures that sensitive backend data or complex object references are not
 * accidentally exposed or serialized to the client front-end.
 */
public class GameStateMapper {

    /**
     * The master mapping method. Takes a full snapshot of an active game session
     * and converts it into a structured DTO that the client can easily consume
     * to render the game UI.
     * 
     * @param session The current backend game session state
     * @return A comprehensive GameStateDTO ready for JSON serialization
     */
    public static GameStateDTO toDTO(GameSession session) {
        Player p1 = session.getPlayer1();
        Player p2 = session.getPlayer2();

        Long winnerPlayerId = session.getWinner() != null
                ? parseLongOrNull(session.getWinner().getId())
                : null;

        String winnerName = session.getWinner() != null
                ? session.getWinner().getUsername()
                : null;

        Long activePlayerId = session.getPhase() == GamePhase.FINISHED
                ? null
                : session.getCurrentTurnPlayer() != null
                        ? parseLongOrNull(session.getCurrentTurnPlayer().getId())
                        : null;

        List<PlayerGameStateDTO> players = List.of(
                toPlayerStateDTO(p1, session.getPlayer1Timeline()),
                toPlayerStateDTO(p2, session.getPlayer2Timeline()));

        int timeLeftSeconds = session.getTimeLeftSeconds();

        return new GameStateDTO(
                session.getPhase(),
                session.getTurnNumber(),
                timeLeftSeconds,
                activePlayerId,
                winnerPlayerId,
                winnerName,
                toCurrentSongDTO(session.getCurrentSong()),
                players,
                session.getLastTurnResult(),
                toChallengeStateDTO(session.getChallengeState(), timeLeftSeconds),
                session.getLastChallengeResult());
    }

    /**
     * Extracts and maps the current state of a challenge, including the remaining
     * time the challenged player has to respond.
     */
    private static ChallengeStateDTO toChallengeStateDTO(ChallengeStateDTO challengeState, int timeLeftSeconds) {
        if (challengeState == null) {
            return null;
        }

        return new ChallengeStateDTO(
                challengeState.challengerPlayerId(),
                challengeState.challengedPlayerId(),
                challengeState.songId(),
                challengeState.originalPlacedIndex(),
                timeLeftSeconds,
                challengeState.challengeAvailable());
    }

    /**
     * Maps an individual player's current status (score, tokens) along with
     * their personal timeline of successfully placed song cards.
     */
    private static PlayerGameStateDTO toPlayerStateDTO(Player player, List<SongCard> timeline) {
        return new PlayerGameStateDTO(
                parseLongOrNull(player.getId()),
                player.getUsername(),
                player.getScore(),
                player.getTokens(),
                toCardDTOList(timeline));
    }

    /**
     * Maps the active song that players are currently guessing or placing.
     */
    private static CurrentSongDTO toCurrentSongDTO(Song song) {
        if (song == null) {
            return null;
        }

        return new CurrentSongDTO(
                parseLongOrNull(song.getId()),
                song.getAudioUrl());
    }

    /**
     * Translates the backend SongCard models in a player's timeline into
     * simplified DTOs containing only the metadata needed for UI rendering.
     */
    private static List<CardDTO> toCardDTOList(List<SongCard> timeline) {
        List<CardDTO> result = new ArrayList<>();

        for (SongCard card : timeline) {
            Song song = card.getSong();

            result.add(new CardDTO(
                    parseLongOrNull(song.getId()),
                    song.getYear(),
                    song.getArtist(),
                    song.getTitle()));
        }

        return result;
    }

    /**
     * Safe parsing utility to convert String IDs from the domain model into
     * Long IDs required by the DTOs, preventing NumberFormatExceptions if an ID is
     * malformed.
     */
    private static Long parseLongOrNull(String value) {
        try {
            return value == null ? null : Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}