package sk.upjs.ics.DAO.postgresqlDAO;

import sk.upjs.ics.DAO.UserDAO;
import sk.upjs.ics.model.User;

public class PostgresUserDAO implements UserDAO {

    //todo: implement methods for UserDAO interface
    @Override
    public User create(User user) {
        return null;
    }

    @Override
    public User update(User user) {
        return null;
    }

    @Override
    public User findById(Long id) {
        return null;
    }

    @Override
    public User findByEmail(String email) {
        return null;
    }

    @Override
    public void deactivate(Long id) {

    }

    @Override
    public User reactivate(Long id) {
        return null;
    }

    @Override
    public void delete(Long id) {

    }
}
