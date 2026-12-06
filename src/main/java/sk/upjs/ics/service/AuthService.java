package sk.upjs.ics.service;

import sk.upjs.ics.DAO.UserDAO;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.User;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;

public class AuthService {

    private static final String PASSWORD_HASH_ALGORITHM = "pbkdf2-sha256";
    private static final int MIN_PASSWORD_HASH_ITERATIONS = 100_000;
    private static final int MAX_PASSWORD_HASH_ITERATIONS = 1_000_000;

    private final UserDAO userDAO = Factory.INSTANCE.getUserDAO();

    public User authenticate(String usernameOrEmail, String password) {
        if (usernameOrEmail == null || usernameOrEmail.isBlank()
                || password == null || password.isEmpty()) {
            return null;
        }

        User user = userDAO.findByUsernameOrEmail(usernameOrEmail.trim());
        if (user == null || !user.isActive()
                || !passwordMatches(password, user.getPasswordHash())) {
            return null;
        }

        return user;
    }

    //todo: finish hash password method

    private boolean passwordMatches(String password, String encodedHash) {
        if (encodedHash == null) {
            return false;
        }

        String[] parts = encodedHash.split("\\$", -1);
        if (parts.length != 4 || !PASSWORD_HASH_ALGORITHM.equals(parts[0])) {
            return false;
        }

        try {
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expectedHash = Base64.getDecoder().decode(parts[3]);
            if (iterations < MIN_PASSWORD_HASH_ITERATIONS
                    || iterations > MAX_PASSWORD_HASH_ITERATIONS
                    || salt.length < 16 || salt.length > 64
                    || expectedHash.length < 16 || expectedHash.length > 64) {
                return false;
            }

            byte[] actualHash = hashPassword(
                    password, salt, iterations, expectedHash.length * 8);
            return MessageDigest.isEqual(expectedHash, actualHash);
        } catch (IllegalArgumentException e) {
            return false;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not verify the stored password hash.", e);
        }
    }

    private byte[] hashPassword(
            String password, byte[] salt, int iterations, int keyLengthBits)
            throws GeneralSecurityException {
        // todo: Derive and return the password key
        throw new UnsupportedOperationException("Password hashing is not implemented yet");
    }

    public User register (String username, String email, String password){

        //todo:
        //1. check data
        //2. check if username and email are unique
        //3. generate a unique salt and hash the password using hashPassword(...)
        //   then store it as pbkdf2-sha256$iterations$saltBase64$hashBase64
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
