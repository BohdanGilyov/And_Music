package sk.upjs.ics.service;

import sk.upjs.ics.DAO.PlaylistDAO;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.Playlist;
import sk.upjs.ics.model.Song;
import java.util.List;

public class PlaylistService {
    private final PlaylistDAO playlistDAO = Factory.INSTANCE.getPlaylistDAO();
    private final UserService userService = Factory.INSTANCE.getUserService();
    private final SongService songService = Factory.INSTANCE.getSongService();

    public List<Playlist> getUserPlaylists(long userId) {
        userService.requireActiveUser(userId);
        return playlistDAO.findByUserId(userId);
    }
    public List<Playlist> getPublicPlaylists() { return playlistDAO.findPublicPlaylists(); }
    public List<Playlist> searchPlaylists(String name) {
        return name == null || name.isBlank() ? List.of() : playlistDAO.findByName(name.trim());
    }
    public List<Playlist> searchOtherPublicPlaylists(long userId, String name) {
        userService.requireActiveUser(userId);
        return searchPlaylists(name).stream()
                .filter(p -> p.isPublic() && p.getUserId() != userId).toList();
    }
    public List<Song> getPlaylistSongs(long userId, long playlistId) {
        userService.requireActiveUser(userId);
        Playlist playlist = playlistDAO.findById(playlistId);
        if (playlist == null || (!playlist.isPublic() && playlist.getUserId() != userId)) {
            throw new IllegalArgumentException("Playlist is not available.");
        }
        return playlistDAO.findSongs(playlistId).stream()
                .filter(song -> playlist.getUserId() == userId
                        ? songService.canAccessSong(userId, song) : song.isPublic()).toList();
    }
    public Playlist createPlaylist(long userId, String name) {
        userService.requireActiveUser(userId);
        Playlist playlist = new Playlist();
        playlist.setUserId(userId);
        playlist.setName(validateName(name));
        playlist.setPublic(false);
        playlistDAO.create(playlist);
        return playlist;
    }
    public Playlist updatePlaylist(long userId, long playlistId, String name, boolean isPublic) {
        Playlist playlist = requireOwnedPlaylist(userId, playlistId);
        playlist.setName(validateName(name));
        playlist.setPublic(isPublic);
        playlistDAO.update(playlist);
        return playlist;
    }
    public void deletePlaylist(long userId, long playlistId) {
        requireOwnedPlaylist(userId, playlistId);
        playlistDAO.delete(playlistId);
    }
    public void addSong(long userId, long playlistId, long songId) {
        requireOwnedPlaylist(userId, playlistId);
        songService.getSongById(userId, songId);
        playlistDAO.addSong(playlistId, songId);
    }
    public void removeSong(long userId, long playlistId, long songId) {
        requireOwnedPlaylist(userId, playlistId);
        playlistDAO.removeSong(playlistId, songId);
    }
    private Playlist requireOwnedPlaylist(long userId, long playlistId) {
        userService.requireActiveUser(userId);
        Playlist playlist = playlistDAO.findById(playlistId);
        if (playlist == null || playlist.getUserId() != userId) {
            throw new IllegalArgumentException("Playlist not found for the current user.");
        }
        return playlist;
    }
    private String validateName(String name) {
        if (name == null || name.isBlank() || name.trim().length() > 150) {
            throw new IllegalArgumentException("Invalid playlist name.");
        }
        return name.trim();
    }
}
