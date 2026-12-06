package sk.upjs.ics.service;

import javafx.scene.Scene;
import sk.upjs.ics.DAO.UserDAO;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.User;

public class AuthService {

    private final UserDAO userDAO = Factory.INSTANCE.getUserDAO();

    public User authenticate(String usernameOrEmail, String password) {
        throw new UnsupportedOperationException("Authentication is not implemented yet");
    }

    public User register (String username, String email, String password){

        //todo:
        //1. check data
        //2. check if username and email are unique
        //3. hash password
        //4. create User
        //5. call userDAO.create(user)


        return null;
    }

    public void changePassword(Long userId, String oldPassword, String newPassword){

        //todo
        //find user
        //check old password
        //hash new password
        //save changes

    }


}
