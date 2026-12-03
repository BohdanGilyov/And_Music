package sk.upjs.ics;

import sk.upjs.ics.DAO.*;
import sk.upjs.ics.DAO.postgresqlDAO.*;

public enum Factory {
    INSTANCE;
    private AlbumDAO albumDAO;
    private ArtistDAO artistDAO;
    private PlaylistDAO playlistDAO;
    private SongDAO songDAO;
    private UserDAO userDAO;

    public AlbumDAO getAlbumDAO() {
        if (albumDAO == null) {
            albumDAO = new PostgresAlbumDAO();
        }
        return albumDAO;
    }

    public ArtistDAO getArtistDAO() {
        if (artistDAO == null) {
            artistDAO = new PostgresArtistDAO();
        }
        return artistDAO;
    }

    public PlaylistDAO getPlaylistDAO() {
        if (playlistDAO == null) {
            playlistDAO = new PostgresPlaylistDAO();
        }
        return playlistDAO;
    }

    public SongDAO getSongDAO() {
        if (songDAO == null) {
            songDAO = new PostgresSongDAO();
        }
        return songDAO;
    }

    public UserDAO getUserDAO() {
        if (userDAO == null) {
            userDAO = new PostgresUserDAO();
        }
        return userDAO;
    }
}

