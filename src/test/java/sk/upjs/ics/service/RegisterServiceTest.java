package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.model.User;

import static org.junit.jupiter.api.Assertions.*;

class RegisterServiceTest extends ServiceTestBase {

    @Test
    void registerAndChangePasswordUseBcrypt() {
        String username = uniqueName();
        String password = "initial-password";
        User user = factory.getRegisterService().register(
                username, username + "@example.com", password);

        assertTrue(user.getPasswordHash().startsWith("$2"));
        assertNotEquals(password, user.getPasswordHash());
        assertEquals(user.getId(), factory.getRegisterService()
                .authenticate(username, password).getId());

        factory.getRegisterService().changePassword(
                user.getId(), password, "replacement-password");

        User updated = factory.getUserDAO().findById(user.getId());
        assertTrue(updated.getPasswordHash().startsWith("$2"));
        assertNull(factory.getRegisterService().authenticate(username, password));
        assertEquals(user.getId(), factory.getRegisterService()
                .authenticate(username, "replacement-password").getId());
    }

    @Test void rejectsMalformedEmailBeforeCreatingAnAccount() {
        var service = factory.getRegisterService();
        String username = uniqueName();
        for (String invalid : new String[]{"invalidemail", ".bad@example.org", "a..b@example.org",
                "a@b", "test@@example.com", "a b@example.org", "a@-example.com", "a@example..org"}) {
            assertThrows(IllegalArgumentException.class, () -> service.register(username, invalid, "valid-password"));
        }
        assertNull(factory.getUserDAO().findByUsernameOrEmail(username));
        String valid = username + "+music@student.upjs.sk";
        assertEquals(valid, service.register(username, " " + valid + " ", "valid-password").getEmail());
    }

    @Test void usernameLimitMatchesPostgresCharacters() {
        var service = factory.getRegisterService();
        String max = "x".repeat(49) + "🎧";
        assertThrows(IllegalArgumentException.class,
                () -> service.register(max + "a", "long@example.org", "valid-pass"));
        assertEquals(max, service.register(max, "limit@example.org", "valid-pass").getUsername());
    }
}
