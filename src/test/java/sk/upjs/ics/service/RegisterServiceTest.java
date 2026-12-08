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

}
