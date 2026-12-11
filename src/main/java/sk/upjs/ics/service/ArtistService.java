package sk.upjs.ics.service;

import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import sk.upjs.ics.DAO.ArtistDAO;
import sk.upjs.ics.DatabaseConnection;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.Artist;
import sk.upjs.ics.model.User;
import java.util.List;

public class ArtistService {
    private final ArtistDAO artistDAO = Factory.INSTANCE.getArtistDAO();
    private final UserService userService = Factory.INSTANCE.getUserService();

    public Artist getArtistById(long id) { return artistDAO.findById(id); }
    public List<Artist> getAllArtists() { return artistDAO.findAll(); }
    public List<Artist> searchArtists(String name) {
        return name == null || name.isBlank() ? List.of() : artistDAO.findByName(name.trim());
    }
    public List<Artist> getManagedArtists(long userId) {
        userService.requireActiveUser(userId);
        return artistDAO.findByUserId(userId);
    }
    public boolean managesArtist(long userId, long artistId) {
        User user = userService.requireActiveUser(userId);
        if (user.getRole() == User.Role.LISTENER) return false;
        return artistDAO.findByUserId(userId).stream().anyMatch(a -> a.getId() == artistId);
    }
    public Artist requireManagedArtist(long userId, long artistId) {
        Artist artist = artistDAO.findById(artistId);
        if (artist == null || !managesArtist(userId, artistId)) {
            throw new IllegalArgumentException("Artist is not managed by this user.");
        }
        return artist;
    }
    public Artist createArtist(long userId, String name, String description) {
        requireMusician(userId);
        Artist artist = new Artist();
        artist.setName(validateName(name));
        artist.setDescription(description);
        TransactionTemplate transaction = new TransactionTemplate(
                new DataSourceTransactionManager(DatabaseConnection.getDataSource()));
        return transaction.execute(status -> {
            artistDAO.create(artist);
            artistDAO.addArtistToUser(userId, artist.getId());
            return artist;
        });
    }
    public Artist updateArtist(long userId, long artistId, String name, String description) {
        Artist artist = requireManagedArtist(userId, artistId);
        artist.setName(validateName(name));
        artist.setDescription(description);
        artistDAO.update(artist);
        return artist;
    }
    public void deleteArtist(long userId, long artistId) {
        TransactionTemplate transaction = new TransactionTemplate(
                new DataSourceTransactionManager(DatabaseConnection.getDataSource()));
        transaction.executeWithoutResult(status -> {
            if (!artistDAO.lockManagedArtist(userId, artistId)) {
                throw new IllegalArgumentException("Artist is not managed by this user.");
            }
            SongService songs = Factory.INSTANCE.getSongService();
            for (var song : songs.getManagedSongs(userId, artistId)) {
                songs.deleteSong(userId, song.getId());
            }
            artistDAO.delete(artistId);
        });
    }

    public void addManager(long userId, long artistId, long newManagerId) {
        requireManagedArtist(userId, artistId);
        requireMusician(newManagerId);
        artistDAO.addArtistToUser(newManagerId, artistId);
    }
    private void requireMusician(long userId) {
        if (userService.requireActiveUser(userId).getRole() == User.Role.LISTENER) {
            throw new IllegalArgumentException("A musician account is required.");
        }
    }
    private String validateName(String name) {
        if (name == null || name.isBlank() || name.trim().length() > 255) {
            throw new IllegalArgumentException("Invalid artist name.");
        }
        return name.trim();
    }
}
