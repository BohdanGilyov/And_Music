package sk.upjs.ics;

import sk.upjs.ics.DAO.*;
import sk.upjs.ics.DAO.postgresqlDAO.*;
import sk.upjs.ics.api.JamendoClient;
import sk.upjs.ics.api.JamendoTrack;
import sk.upjs.ics.service.*;

import java.io.IOException;
import java.util.List;

public enum Factory {
    INSTANCE;

    private AlbumDAO albumDAO;
    private ArtistDAO artistDAO;
    private PlaylistDAO playlistDAO;
    private SongDAO songDAO;
    private UserDAO userDAO;
    private GenreDAO genreDAO;
    private MoodDAO moodDAO;
    private FavoriteSongDAO favoriteSongDAO;
    private PlaybackHistoryDAO playbackHistoryDAO;
    private JamendoClient jamendoClient;
    private JamendoImportDAO jamendoImportDAO;
    private MusicService musicService;
    private UserService userService;
    private PlaylistService playlistService;
    private AlbumService albumService;
    private ArtistService artistService;
    private SongService songService;
    private FavoriteSongService favoriteSongService;
    private PlaybackHistoryService playbackHistoryService;
    private RegisterService registerService;
    private RecommendationService recommendationService;
    private DiscoverService discoverService;
    private SearchService searchService;
    private PlaybackService playbackService;
    private AudioStorageService audioStorageService;
    private SongUploadService songUploadService;

    public synchronized AlbumDAO getAlbumDAO() {
        if (albumDAO == null) albumDAO = new PostgresAlbumDAO();
        return albumDAO;
    }
    public synchronized ArtistDAO getArtistDAO() {
        if (artistDAO == null) artistDAO = new PostgresArtistDAO();
        return artistDAO;
    }
    public synchronized PlaylistDAO getPlaylistDAO() {
        if (playlistDAO == null) playlistDAO = new PostgresPlaylistDAO();
        return playlistDAO;
    }
    public synchronized SongDAO getSongDAO() {
        if (songDAO == null) songDAO = new PostgresSongDAO();
        return songDAO;
    }
    public synchronized UserDAO getUserDAO() {
        if (userDAO == null) userDAO = new PostgresUserDAO();
        return userDAO;
    }
    public synchronized GenreDAO getGenreDAO() {
        if (genreDAO == null) genreDAO = new PostgresGenreDAO();
        return genreDAO;
    }
    public synchronized MoodDAO getMoodDAO() {
        if (moodDAO == null) moodDAO = new PostgresMoodDAO();
        return moodDAO;
    }
    public synchronized FavoriteSongDAO getFavoriteSongDAO() {
        if (favoriteSongDAO == null) favoriteSongDAO = new PostgresFavoriteSongDAO();
        return favoriteSongDAO;
    }
    public synchronized PlaybackHistoryDAO getPlaybackHistoryDAO() {
        if (playbackHistoryDAO == null) playbackHistoryDAO = new PostgresPlaybackHistoryDAO();
        return playbackHistoryDAO;
    }
    public synchronized JamendoClient getJamendoClient() {
        if (jamendoClient == null) jamendoClient = new JamendoClient();
        return jamendoClient;
    }
    public synchronized JamendoDAO getJamendoDAO() { return getJamendoClient(); }
    public synchronized JamendoImportDAO getJamendoImportDAO() {
        if (jamendoImportDAO == null) jamendoImportDAO = new JamendoImportDAO();
        return jamendoImportDAO;
    }
    public synchronized MusicService getMusicService() {
        // Resolve Jamendo only when a network search is actually requested.
        if (musicService == null) musicService = new MusicService(
                query -> getJamendoDAO().search(query), getJamendoImportDAO());
        return musicService;
    }
    public synchronized UserService getUserService() {
        if (userService == null) userService = new UserService();
        return userService;
    }
    public synchronized PlaylistService getPlaylistService() {
        if (playlistService == null) playlistService = new PlaylistService();
        return playlistService;
    }
    public synchronized AlbumService getAlbumService() {
        if (albumService == null) albumService = new AlbumService();
        return albumService;
    }
    public synchronized ArtistService getArtistService() {
        if (artistService == null) artistService = new ArtistService();
        return artistService;
    }
    public synchronized SongService getSongService() {
        if (songService == null) songService = new SongService();
        return songService;
    }
    public synchronized RegisterService getRegisterService() {
        if (registerService == null) registerService = new RegisterService();
        return registerService;
    }
    public synchronized FavoriteSongService getFavoriteSongService() {
        if (favoriteSongService == null) favoriteSongService = new FavoriteSongService();
        return favoriteSongService;
    }
    public synchronized PlaybackHistoryService getPlaybackHistoryService() {
        if (playbackHistoryService == null) playbackHistoryService = new PlaybackHistoryService();
        return playbackHistoryService;
    }
    public synchronized RecommendationService getRecommendationService() {
        if (recommendationService == null) recommendationService = new RecommendationService();
        return recommendationService;
    }
    public synchronized DiscoverService getDiscoverService() {
        if (discoverService == null) discoverService = new DiscoverService();
        return discoverService;
    }
    public synchronized SearchService getSearchService() {
        if (searchService == null) searchService = new SearchService(getSongDAO(), getArtistDAO(),
                getAlbumDAO(), new JamendoDAO() {
                    @Override public List<JamendoTrack> search(String query)
                            throws IOException, InterruptedException {
                        return getJamendoDAO().search(query);
                    }
                    @Override public List<JamendoTrack> search(String query, List<String> tags)
                            throws IOException, InterruptedException {
                        return getJamendoDAO().search(query, tags);
                    }
                });
        return searchService;
    }
    public synchronized PlaybackService getPlaybackService() {
        if (playbackService == null) playbackService = new PlaybackService(getMusicService(),
                getSongService(), getPlaybackHistoryService(), getUserService());
        return playbackService;
    }
    public synchronized AudioStorageService getAudioStorageService() {
        if (audioStorageService == null) audioStorageService = new AudioStorageService();
        return audioStorageService;
    }
    public synchronized SongUploadService getSongUploadService() {
        if (songUploadService == null) songUploadService = new SongUploadService(
                getAudioStorageService(), getSongService(), getArtistService());
        return songUploadService;
    }
}
