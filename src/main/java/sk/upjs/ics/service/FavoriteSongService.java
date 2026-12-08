package sk.upjs.ics.service;

import sk.upjs.ics.DAO.FavoriteSongDAO;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.Song;
import java.util.List;

public class FavoriteSongService {
    private final FavoriteSongDAO favoriteDAO = Factory.INSTANCE.getFavoriteSongDAO();
    private final UserService userService = Factory.INSTANCE.getUserService();
    private final SongService songService = Factory.INSTANCE.getSongService();

    public List<Song> getFavorites(long userId) {
        userService.requireActiveUser(userId);
        return favoriteDAO.findByUserId(userId).stream()
                .filter(song -> songService.canAccessSong(userId, song)).toList();
    }
    public boolean isFavorite(long userId, long songId) {
        songService.getSongById(userId, songId);
        return favoriteDAO.isFavorite(userId, songId);
    }
    public void addFavorite(long userId, long songId) {
        songService.getSongById(userId, songId);
        favoriteDAO.add(userId, songId);
    }
    public void removeFavorite(long userId, long songId) {
        userService.requireActiveUser(userId);
        favoriteDAO.remove(userId, songId);
    }
}
