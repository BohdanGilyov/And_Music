package sk.upjs.ics.service;

import sk.upjs.ics.DAO.UserDAO;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.User;

public class UserService {

    private final UserDAO userDAO = Factory.INSTANCE.getUserDAO();

    public User createUser(User user) {
        return userDAO.create(user);
    }

    public User getUserById(Long id) {
        return userDAO.findById(id);
    }

    public User getUserByEmail(String email) {
        return userDAO.findByEmail(email);
    }

    public User updateUser(User user) {
        return userDAO.update(user);
    }

    public void deactivateUser(Long id) {
        userDAO.deactivate(id);
    }

    public User reactivateUser(Long id) {
        return userDAO.reactivate(id);
    }

    public void deleteUser(Long id) {
        userDAO.delete(id);
    }
}
