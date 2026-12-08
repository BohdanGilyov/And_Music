package sk.upjs.ics.DAO.postgresqlDAO;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.Factory;
import sk.upjs.ics.DAO.*;
import sk.upjs.ics.model.*;
import sk.upjs.ics.service.RegisterService;
import java.util.Locale;
import static org.junit.jupiter.api.Assertions.*;

class PostgresUserDAOTest extends DaoTestBase {
    private final UserDAO dao = Factory.INSTANCE.getUserDAO();
    @Test
    void testCreateAndFindById() {
        User user = newUser();
        assertNotNull(user.getId());
        assertNotNull(user.getCreatedAt());
        assertNotNull(user.getUpdatedAt());
        User found = dao.findById(user.getId());
        assertEquals(user.getUsername(), found.getUsername());
        assertEquals(user.getEmail(), found.getEmail());
        assertEquals(user.getPasswordHash(), found.getPasswordHash());
        assertEquals(User.Role.LISTENER, found.getRole());
        assertTrue(found.isActive());
    }

    @Test
    void testFindByEmailAndUsername() {
        User user = newUser();
        assertEquals(user.getId(), dao.findByEmail(user.getEmail().toUpperCase(Locale.ROOT)).getId());
        assertEquals(user.getId(), dao.findByUsernameOrEmail(user.getUsername().toUpperCase(Locale.ROOT)).getId());
        assertEquals(user.getId(), dao.findByUsernameOrEmail(user.getEmail()).getId());
    }

    @Test
    void testUpdate() {
        User user = newUser();
        user.setUsername(uniqueName());
        user.setRole(User.Role.ARTIST);
        user.setPasswordHash("new_hash");
        User updated = dao.update(user);
        assertEquals(user.getUsername(), updated.getUsername());
        assertEquals(User.Role.ARTIST, dao.findById(user.getId()).getRole());
        assertEquals("new_hash", dao.findById(user.getId()).getPasswordHash());
    }

    @Test
    void testDeactivateAndReactivate() {
        User user = newUser();
        dao.deactivate(user.getId());
        assertFalse(dao.findById(user.getId()).isActive());
        assertTrue(dao.reactivate(user.getId()).isActive());
        assertTrue(dao.findById(user.getId()).isActive());
    }

    @Test
    void testDeleteAndNotFound() {
        User user = newUser();
        dao.delete(user.getId());
        assertNull(dao.findById(user.getId()));
        assertNull(dao.findByEmail(user.getEmail()));
        assertNull(dao.findByUsernameOrEmail(user.getUsername()));
        assertNull(dao.reactivate(-1L));
    }

    @Test
    void testDuplicateEmail() {
        User user = newUser();
        User duplicate = new User();
        duplicate.setUsername(uniqueName());
        duplicate.setEmail(user.getEmail());
        duplicate.setPasswordHash("test_hash");
        assertThrows(IllegalArgumentException.class, () -> dao.create(duplicate));
    }

    @Test
    void testAuthentication() {
        RegisterService auth = new RegisterService();
        String username = uniqueName();
        String email = username + "@example.com";
        User user = auth.register(username, email, "TestPassword123");
        assertNotEquals("TestPassword123", user.getPasswordHash());
        assertNotNull(auth.authenticate(username, "TestPassword123"));
        assertNotNull(auth.authenticate(email, "TestPassword123"));
        assertNull(auth.authenticate(username, "WrongPassword"));
        auth.changePassword(user.getId(), "TestPassword123", "NewPassword123");
        assertNull(auth.authenticate(username, "TestPassword123"));
        assertNotNull(auth.authenticate(username, "NewPassword123"));
        dao.deactivate(user.getId());
        assertNull(auth.authenticate(username, "NewPassword123"));
        dao.reactivate(user.getId());
        assertNotNull(auth.authenticate(username, "NewPassword123"));
    }
}
