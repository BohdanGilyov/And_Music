package sk.upjs.ics.DAO.postgresqlDAO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.ics.model.User;
import sk.upjs.ics.service.RegisterService;

import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PostgresUserDAOTest {
    private final PostgresUserDAO userDAO = new PostgresUserDAO();
    private User user;

    @BeforeEach
    void setUp() {
        String username = "test_" + UUID.randomUUID();
        User newUser = new User();
        newUser.setUsername(username);
        newUser.setEmail(username + "@example.com");
        newUser.setPasswordHash("test_hash");
        newUser.setRole(User.Role.LISTENER);
        newUser.setActive(true);
        user = userDAO.create(newUser);
    }

    @AfterEach
    void tearDown() {
        if (user != null && user.getId() != null) {
            userDAO.delete(user.getId());
        }
    }

    @Test
    void testCreate() {
        assertNotNull(user);
        assertNotNull(user.getId());
        assertNotNull(user.getCreatedAt());
        assertNotNull(user.getUpdatedAt());
        assertEquals(User.Role.LISTENER, user.getRole());
        assertTrue(user.isActive());
    }

    @Test
    void testFindById() {
        User found = userDAO.findById(user.getId());
        assertNotNull(found);
        assertEquals(user.getId(), found.getId());
        assertEquals(user.getUsername(), found.getUsername());
        assertEquals(user.getEmail(), found.getEmail());
        assertEquals(user.getPasswordHash(), found.getPasswordHash());
    }

    @Test
    void testFindByEmail() {
        User found = userDAO.findByEmail(user.getEmail().toUpperCase(Locale.ROOT));
        assertNotNull(found);
        assertEquals(user.getId(), found.getId());
    }

    @Test
    void testFindByUsernameOrEmail() {
        User byUsername = userDAO.findByUsernameOrEmail(user.getUsername().toUpperCase(Locale.ROOT));
        User byEmail = userDAO.findByUsernameOrEmail(user.getEmail());
        assertNotNull(byUsername);
        assertNotNull(byEmail);
        assertEquals(user.getId(), byUsername.getId());
        assertEquals(user.getId(), byEmail.getId());
    }

    @Test
    void testUpdate() {
        String newUsername = "updated_" + UUID.randomUUID();
        user.setUsername(newUsername);
        user.setRole(User.Role.ARTIST);
        User updated = userDAO.update(user);
        assertNotNull(updated);
        assertEquals(newUsername, updated.getUsername());
        assertEquals(User.Role.ARTIST, updated.getRole());
        User found = userDAO.findById(user.getId());
        assertNotNull(found);
        assertEquals(newUsername, found.getUsername());
        assertEquals(User.Role.ARTIST, found.getRole());
    }

    @Test
    void testDeactivateAndReactivate() {
        userDAO.deactivate(user.getId());
        User deactivated = userDAO.findById(user.getId());
        assertNotNull(deactivated);
        assertFalse(deactivated.isActive());
        User reactivated = userDAO.reactivate(user.getId());
        assertNotNull(reactivated);
        assertTrue(reactivated.isActive());
        assertTrue(userDAO.findById(user.getId()).isActive());
    }

    @Test
    void testDelete() {
        Long id = user.getId();
        userDAO.delete(id);
        assertNull(userDAO.findById(id));
        user = null;
    }

    @Test
    void testDuplicateEmail() {
        User duplicate = new User();
        duplicate.setUsername("duplicate_" + UUID.randomUUID());
        duplicate.setEmail(user.getEmail());
        duplicate.setPasswordHash("test_hash");
        assertThrows(IllegalArgumentException.class, () -> {
            User saved = userDAO.create(duplicate);
            if (saved != null && saved.getId() != null) {
                userDAO.delete(saved.getId());
            }
        });
    }

    @Test
    void testUserNotFound() {
        assertNull(userDAO.findById(-1L));
        assertNull(userDAO.findByUsernameOrEmail(UUID.randomUUID().toString()));
    }

    @Test
    void testAuthentication() {
        RegisterService auth = new RegisterService();
        String username = "auth_" + UUID.randomUUID();
        String email = username + "@example.com";
        String password = "TestPassword123";
        String newPassword = "NewPassword123";
        User registered = auth.register(username, email, password);
        assertNotNull(registered);
        try {
            assertNotEquals(password, registered.getPasswordHash());
            assertNotNull(auth.authenticate(username, password));
            assertNotNull(auth.authenticate(email, password));
            assertNull(auth.authenticate(username, "WrongPassword"));
            auth.changePassword(registered.getId(), password, newPassword);
            assertNull(auth.authenticate(username, password));
            assertNotNull(auth.authenticate(username, newPassword));
            userDAO.deactivate(registered.getId());
            assertNull(auth.authenticate(username, newPassword));
            userDAO.reactivate(registered.getId());
            assertNotNull(auth.authenticate(username, newPassword));
        } finally {
            userDAO.delete(registered.getId());
        }
    }
}
