package sk.upjs.ics.DAO.postgresqlDAO;

import sk.upjs.ics.DAO.UserDAO;
import sk.upjs.ics.model.User;

public class PostgresUserDAO implements UserDAO {

    // TODO: implement sql operations using DatabaseConnection.

    @Override
    public User create(User user) {
        throw new UnsupportedOperationException("UserDAO.create is not implemented yet");
    }

    @Override
    public User update(User user) {
        throw new UnsupportedOperationException("UserDAO.update is not implemented yet");
    }

    @Override
    public User findById(Long id) {
        throw new UnsupportedOperationException("UserDAO.findById is not implemented yet");
    }

    @Override
    public User findByEmail(String email) {
        throw new UnsupportedOperationException("UserDAO.findByEmail is not implemented yet");
    }

    @Override
    public User findByUsernameOrEmail(String usernameOrEmail) {
        // TODO: Find by case-insensitive username or email and map password_hash and active.
        // Return null when no user matches.
        throw new UnsupportedOperationException(
                "UserDAO.findByUsernameOrEmail is not implemented yet");
    }

    @Override
    public void deactivate(Long id) {
        throw new UnsupportedOperationException("UserDAO.deactivate is not implemented yet");
    }

    @Override
    public User reactivate(Long id) {
        throw new UnsupportedOperationException("UserDAO.reactivate is not implemented yet");
    }

    @Override
    public void delete(Long id) {
        throw new UnsupportedOperationException("UserDAO.delete is not implemented yet");
    }
}