package sk.upjs.ics.DAO.postgresqlDAO;

import sk.upjs.ics.DAO.PlaylistDAO;
import sk.upjs.ics.model.Playlist;
import sk.upjs.ics.model.Song;

import java.util.List;

public class PostgresPlaylistDAO implements PlaylistDAO {

    //todo: implement methods for interacting with PostgreSQL database
    @Override
    public Playlist findById(long id) {
        return null;
    }

    @Override
    public List<Playlist> findByUserId(long userId) {
        throw new UnsupportedOperationException(
                "TODO: PostgresPlaylistDAO.findByUserId is not implemented yet.");
    }

    @Override
    public List<Playlist> findPublicPlaylists() {
        return List.of();
    }

    @Override
    public List<Playlist> findByName(String name) {
        return List.of();
    }

    @Override
    public void create(Playlist playlist) {

    }

    @Override
    public void update(Playlist playlist) {

    }

    @Override
    public void delete(long id) {

    }

    @Override
    public List<Song> findSongs(long playlistId) {
        throw new UnsupportedOperationException(
                "TODO: PostgresPlaylistDAO.findSongs is not implemented yet.");
    }

    @Override
    public void addSong(long playlistId, long songId) {
        throw new UnsupportedOperationException(
                "TODO: Insert into playlist_songs and assign the next playlist position.");
    }

    @Override
    public void removeSong(long playlistId, long songId) {

    }
}
