package sk.upjs.ics.service;

import sk.upjs.ics.DAO.PlaylistDAO;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.Playlist;
import sk.upjs.ics.model.Song;

import java.util.List;
import java.util.Objects;

public class PlaylistService {

    private final PlaylistDAO playlistDAO = Factory.INSTANCE.getPlaylistDAO();

    public List<Playlist> getUserPlaylists(long userId) {
        requireValidUserId(userId);
        return playlistDAO.findByUserId(userId);
    }

    public List<Song> getPlaylistSongs(long userId, long playlistId) {
        Playlist playlist = requireOwnedPlaylist(userId, playlistId);
        return playlistDAO.findSongs(playlist.getId());
    }

    public void addSongToPlaylist(long userId, long playlistId, long songId) {
        Playlist playlist = requireOwnedPlaylist(userId, playlistId);
        if (songId <= 0) {
            throw new IllegalArgumentException("Invalid song ID.");
        }

        boolean alreadyAdded = playlistDAO.findSongs(playlistId).stream()
                .anyMatch(song -> Objects.equals(song.getId(), songId));
        if (alreadyAdded) {
            return;
        }

        playlistDAO.addSong(playlist.getId(), songId);
        boolean persisted = playlistDAO.findSongs(playlistId).stream()
                .anyMatch(song -> Objects.equals(song.getId(), songId));
        if (!persisted) {
            throw new IllegalStateException("Could not verify the song was added to the playlist.");
        }
    }

    public Playlist createPlaylist(long userId, String name) {
        requireValidUserId(userId);
        String normalizedName = validateName(name);

        Playlist playlist = new Playlist();
        playlist.setUserId(userId);
        playlist.setName(normalizedName);
        playlist.setPublic(false);
        playlistDAO.create(playlist);

        if (playlist.getId() == null) {
            throw new UnsupportedOperationException(
                    "PlaylistDAO.create must persist the playlist and set its generated ID.");
        }

        Playlist persisted = playlistDAO.findById(playlist.getId());
        if (persisted == null || persisted.getUserId() != userId) {
            throw new IllegalStateException("Could not verify the created playlist.");
        }
        return persisted;
    }

    public Playlist updatePlaylist(long userId, long playlistId, String name, boolean isPublic) {
        Playlist playlist = requireOwnedPlaylist(userId, playlistId);
        playlist.setName(validateName(name));
        playlist.setPublic(isPublic);
        playlistDAO.update(playlist);

        Playlist persisted = playlistDAO.findById(playlistId);
        if (persisted == null || persisted.getUserId() != userId
                || !Objects.equals(persisted.getName(), playlist.getName())
                || persisted.isPublic() != isPublic) {
            throw new IllegalStateException("Could not verify the updated playlist.");
        }
        return persisted;
    }

    public void deletePlaylist(long userId, long playlistId) {
        requireOwnedPlaylist(userId, playlistId);
        playlistDAO.delete(playlistId);

        boolean stillOwnedByUser = playlistDAO.findByUserId(userId).stream()
                .anyMatch(playlist -> Objects.equals(playlist.getId(), playlistId));
        if (stillOwnedByUser || playlistDAO.findById(playlistId) != null) {
            throw new IllegalStateException("Playlist was not deleted.");
        }
    }

    private Playlist requireOwnedPlaylist(long userId, long playlistId) {
        requireValidUserId(userId);
        if (playlistId <= 0) {
            throw new IllegalArgumentException("Invalid playlist ID.");
        }

        return playlistDAO.findByUserId(userId).stream()
                .filter(playlist -> Objects.equals(playlist.getId(), playlistId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Playlist not found for the current user."));
    }

    private void requireValidUserId(long userId) {
        if (userId <= 0) {
            throw new IllegalArgumentException("A saved user account is required.");
        }
    }

    private String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Playlist name must not be empty.");
        }
        String normalizedName = name.trim();
        if (normalizedName.length() > 150) {
            throw new IllegalArgumentException("Playlist name must be 150 characters or fewer.");
        }
        return normalizedName;
    }
}
