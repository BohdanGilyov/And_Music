package sk.upjs.ics.service;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import sk.upjs.ics.DAO.UserDAO;
import sk.upjs.ics.Factory;
import sk.upjs.ics.model.User;

import java.util.regex.Pattern;

public class RegisterService {
    public static final int MAX_USERNAME_LENGTH = 50;
    private static final String EMAIL_ATOM = "[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+";
    private static final String DOMAIN_LABEL = "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?";
    private static final Pattern EMAIL = Pattern.compile(
            EMAIL_ATOM + "(?:\\." + EMAIL_ATOM + ")*@(?:" + DOMAIN_LABEL + "\\.)+[A-Za-z]{2,63}");

    private final UserDAO userDAO = Factory.INSTANCE.getUserDAO();
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public User authenticate(String usernameOrEmail, String password) {
        if (usernameOrEmail == null || usernameOrEmail.isBlank()
                || password == null || password.isEmpty()) {
            return null;
        }

        User user = userDAO.findByUsernameOrEmail(usernameOrEmail.trim());
        if (user == null || !user.isActive()
                || !passwordEncoder.matches(password, user.getPasswordHash())) {
            return null;
        }

        return user;
    }

    private String hashPassword(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password must not be empty.");
        }

        return passwordEncoder.encode(password);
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
            if (username.codePointCount(0, username.length()) > MAX_USERNAME_LENGTH) {
                throw new IllegalArgumentException("Username is too long.");
            }
            email = email.trim();
            if (email.length() > 255 || email.indexOf('@') > 64 || !EMAIL.matcher(email).matches()) {
                throw new IllegalArgumentException("Invalid email address.");
            }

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
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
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
