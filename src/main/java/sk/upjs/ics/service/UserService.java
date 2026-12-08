package sk.upjs.ics.service;

import sk.upjs.ics.DAO.UserDAO;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.User;

public class UserService {
    private final UserDAO userDAO = Factory.INSTANCE.getUserDAO();

    // Existing methods retained for compatibility. Registration uses RegisterService.
    public User createUser(User user) { return userDAO.create(user); }
    public User getUserById(Long id) { return userDAO.findById(id); }
    public User getUserByEmail(String email) { return userDAO.findByEmail(email); }
    public User updateUser(User user) { return userDAO.update(user); }
    public void deactivateUser(Long id) { userDAO.deactivate(id); }
    public User reactivateUser(Long id) { return userDAO.reactivate(id); }
    public void deleteUser(Long id) { userDAO.delete(id); }

    public User requireActiveUser(long userId) {
        User user = userDAO.findById(userId);
        if (user == null || !user.isActive()) {
            throw new IllegalArgumentException("An active user account is required.");
        }
        return user;
    }

    public User updateProfile(long userId, String username, String email) {
        User user = requireActiveUser(userId);
        if (username == null || username.isBlank() || username.trim().length() > 50
                || email == null || email.isBlank() || email.trim().length() > 255) {
            throw new IllegalArgumentException("Invalid username or email.");
        }
        username = username.trim();
        email = email.trim();
        User byName = userDAO.findByUsernameOrEmail(username);
        User byEmail = userDAO.findByUsernameOrEmail(email);
        if ((byName != null && !byName.getId().equals(user.getId()))
                || (byEmail != null && !byEmail.getId().equals(user.getId()))) {
            throw new IllegalArgumentException("Username or email is already registered.");
        }
        user.setUsername(username);
        user.setEmail(email);
        return userDAO.update(user);
    }

    public User becomeArtist(long userId) {
        User user = requireActiveUser(userId);
        if (user.getRole() == User.Role.LISTENER) {
            user.setRole(User.Role.ARTIST);
            return userDAO.update(user);
        }
        return user;
    }
}
