package sk.upjs.ics.DAO;

import sk.upjs.ics.model.User;

public interface UserDAO {

    User create(User user);

    User update(User user);

    User findById(Long id);

    User findByEmail(String email);

    User findByUsernameOrEmail(String usernameOrEmail);

    void deactivate(Long id);

    User reactivate(Long id);

    void delete(Long id);

}