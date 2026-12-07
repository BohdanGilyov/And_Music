package sk.upjs.ics.service;

import sk.upjs.ics.DAO.UserDAO;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.User;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public class RegisterService {

    private static final String PASSWORD_HASH_ALGORITHM = "pbkdf2-sha256";
    private static final int MIN_PASSWORD_HASH_ITERATIONS = 100_000;
    private static final int MAX_PASSWORD_HASH_ITERATIONS = 1_000_000;
    private static final int PASSWORD_HASH_ITERATIONS = 600_000;
    private static final int PASSWORD_SALT_BYTES = 16;
    private static final int PASSWORD_HASH_BYTES = 32;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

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

            byte[] actualHash = derivePasswordHash(
                    password, salt, iterations, expectedHash.length * 8);
            return MessageDigest.isEqual(expectedHash, actualHash);
        } catch (IllegalArgumentException e) {
            return false;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not verify the stored password hash.", e);
        }
    }

    private String hashPassword(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password must not be empty.");
        }

        byte[] salt = new byte[PASSWORD_SALT_BYTES];
        SECURE_RANDOM.nextBytes(salt);
        try {
            byte[] hash = derivePasswordHash(
                    password, salt, PASSWORD_HASH_ITERATIONS, PASSWORD_HASH_BYTES * 8);
            return PASSWORD_HASH_ALGORITHM + "$" + PASSWORD_HASH_ITERATIONS + "$"
                    + Base64.getEncoder().encodeToString(salt) + "$"
                    + Base64.getEncoder().encodeToString(hash);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not hash the password.", e);
        }
    }

    private byte[] derivePasswordHash(
            String password, byte[] salt, int iterations, int keyLengthBits)
            throws GeneralSecurityException {
        PBEKeySpec keySpec = new PBEKeySpec(
                password.toCharArray(), salt, iterations, keyLengthBits);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(keySpec)
                    .getEncoded();
        } finally {
            keySpec.clearPassword();
        }
    }

    public User register (String username, String email, String password){

            // 1. Перевірка введених даних
            if (username == null || username.isBlank()) {
                throw new IllegalArgumentException(
                        "Username must not be empty.");
            }

            if (email == null || email.isBlank()) {
                throw new IllegalArgumentException(
                        "Email must not be empty.");
            }

            if (password == null || password.length() < 8) {
                throw new IllegalArgumentException(
                        "Password must contain at least 8 characters.");
            }

            username = username.trim();
            email = email.trim();

            // 2. Перевірка унікальності username
            if (userDAO.findByUsernameOrEmail(username) != null) {
                throw new IllegalArgumentException(
                        "Username is already taken.");
            }

            // 3. Перевірка унікальності email
            if (userDAO.findByUsernameOrEmail(email) != null) {
                throw new IllegalArgumentException(
                        "Email is already registered.");
            }

            // 4. Створення користувача
            User user = new User();

            user.setUsername(username);
            user.setEmail(email);

            // Пароль хешується перед збереженням
            user.setPasswordHash(hashPassword(password));

            // Значення за замовчуванням вже є в User
            user.setRole(User.Role.LISTENER);
            user.setActive(true);

            // 5. Збереження в базі даних
            return userDAO.create(user);


    }


    public void changePassword(
            Long userId,
            String oldPassword,
            String newPassword) {

        // 1. Перевірка вхідних даних
        if (userId == null) {
            throw new IllegalArgumentException(
                    "User ID must not be null.");
        }

        if (oldPassword == null || oldPassword.isEmpty()) {
            throw new IllegalArgumentException(
                    "Old password must not be empty.");
        }

        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException(
                    "New password must contain at least 8 characters.");
        }

        // 2. Знаходимо користувача
        User user = userDAO.findById(userId);

        if (user == null) {
            throw new IllegalArgumentException(
                    "User not found.");
        }

        // 3. Перевіряємо старий пароль
        if (!passwordMatches(oldPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException(
                    "Old password is incorrect.");
        }

        // 4. Хешуємо новий пароль
        String newPasswordHash = hashPassword(newPassword);

        user.setPasswordHash(newPasswordHash);

        // 5. Зберігаємо зміни
        userDAO.update(user);
    }



}
