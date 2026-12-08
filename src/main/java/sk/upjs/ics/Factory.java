package sk.upjs.ics;

import sk.upjs.ics.DAO.*;
import sk.upjs.ics.DAO.postgresqlDAO.*;
import sk.upjs.ics.api.JamendoClient;
import sk.upjs.ics.service.AlbumService;
import sk.upjs.ics.service.ArtistService;
import sk.upjs.ics.service.RegisterService;
import sk.upjs.ics.service.MusicService;
import sk.upjs.ics.service.PlaylistService;
import sk.upjs.ics.service.SongService;
import sk.upjs.ics.service.UserService;

public enum Factory {
    INSTANCE;

    private AlbumDAO albumDAO;
    private ArtistDAO artistDAO;
    private PlaylistDAO playlistDAO;
    private SongDAO songDAO;
    private UserDAO userDAO;
    private JamendoClient jamendoClient;
    private JamendoImportDAO jamendoImportDAO;
    private MusicService musicService;
    private UserService userService;
    private PlaylistService playlistService;
    private AlbumService albumService;
    private ArtistService artistService;
    private SongService songService;
    private RegisterService registerService;

    public synchronized AlbumDAO getAlbumDAO() {
        if (albumDAO == null) {
            albumDAO = new PostgresAlbumDAO();
        }
        return albumDAO;
    }

    public synchronized ArtistDAO getArtistDAO() {
        if (artistDAO == null) {
            artistDAO = new PostgresArtistDAO();
        }
        return artistDAO;
    }

    public synchronized PlaylistDAO getPlaylistDAO() {
        if (playlistDAO == null) {
            playlistDAO = new PostgresPlaylistDAO();
        }
        return playlistDAO;
    }

    public synchronized SongDAO getSongDAO() {
        if (songDAO == null) {
            songDAO = new PostgresSongDAO();
        }
        return songDAO;
    }

    public synchronized UserDAO getUserDAO() {
        if (userDAO == null) {
            userDAO = new PostgresUserDAO();
        }
        return userDAO;
    }

    public synchronized JamendoClient getJamendoClient() {
        if (jamendoClient == null) {
            jamendoClient = new JamendoClient();
        }
        return jamendoClient;
    }

    public synchronized JamendoImportDAO getJamendoImportDAO() {
        if (jamendoImportDAO == null) {
            jamendoImportDAO = new JamendoImportDAO();
        }
        return jamendoImportDAO;
    }

    public synchronized MusicService getMusicService() {
        if (musicService == null) {
            musicService = new MusicService(getJamendoClient(), getJamendoImportDAO());
        }
        return musicService;
    }

    public synchronized UserService getUserService() {
        if (userService == null) {
            userService = new UserService();
        }
        return userService;
    }

    public synchronized PlaylistService getPlaylistService() {
        if (playlistService == null) {
            playlistService = new PlaylistService();
        }
        return playlistService;
    }

    public synchronized AlbumService getAlbumService() {
        if (albumService == null) {
            albumService = new AlbumService();
        }
        return albumService;
    }

    public synchronized ArtistService getArtistService() {
        if (artistService == null) {
            artistService = new ArtistService();
        }
        return artistService;
    }

    public synchronized SongService getSongService() {
        if (songService == null) {
            songService = new SongService();
        }
        return songService;
    }

    public synchronized RegisterService getRegisterService() {
        if (registerService == null) {
            registerService = new RegisterService();
        }
        return registerService;
    }
}