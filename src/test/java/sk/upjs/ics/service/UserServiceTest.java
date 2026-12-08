package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.model.*;
import static org.junit.jupiter.api.Assertions.*;
public class UserServiceTest extends ServiceTestBase {
    @Test
    void testProfileUpdate() {
        User user = newUser();
        String name = uniqueName();
        User updated = factory.getUserService().updateProfile(user.getId(), " " + name + " ", name + "@example.com");
        assertEquals(name, updated.getUsername());
        assertEquals(user.getPasswordHash(), updated.getPasswordHash());
        assertEquals(user.getRole(), updated.getRole());
        assertEquals(updated.getEmail(), factory.getUserDAO().findById(user.getId()).getEmail());
    }
    @Test
    void testDuplicateAndInvalidProfile() {
        User user = newUser();
        User other = newUser();
        assertThrows(IllegalArgumentException.class, () -> factory.getUserService()
                .updateProfile(user.getId(), other.getUsername(), user.getEmail()));
        assertThrows(IllegalArgumentException.class, () -> factory.getUserService()
                .updateProfile(user.getId(), " ", user.getEmail()));
        assertEquals(user.getUsername(), factory.getUserDAO().findById(user.getId()).getUsername());
    }
    @Test
    void testBecomeArtistAndInactiveAccount() {
        User user = newUser();
        assertEquals(User.Role.ARTIST, factory.getUserService().becomeArtist(user.getId()).getRole());
        assertEquals(User.Role.ARTIST, factory.getUserService().becomeArtist(user.getId()).getRole());
        factory.getUserService().deactivateUser(user.getId());
        assertThrows(IllegalArgumentException.class, () -> factory.getUserService().becomeArtist(user.getId()));
    }
}
