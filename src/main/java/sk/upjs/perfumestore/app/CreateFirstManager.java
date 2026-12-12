package sk.upjs.perfumestore.app;

import de.mkammerer.argon2.Argon2Factory;
import sk.upjs.perfumestore.config.Factory;
import sk.upjs.perfumestore.user.UserAccount;

import java.util.Scanner;
import java.util.TimeZone;

public class CreateFirstManager {

    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        Factory factory = Factory.INSTANCE;

        try (Scanner scanner = new Scanner(System.in)) {
            var userDao = factory.getUserAccountDao();

            if (!userDao.findAllByRole(UserAccount.Role.MANAGER).isEmpty()) {
                System.out.println("A manager already exists.");
                return;
            }

            System.out.print("Email: ");
            String email = scanner.nextLine().trim().toLowerCase();

            if (userDao.existsByEmail(email)) {
                System.out.println("This email is already in use.");
                return;
            }

            System.out.print("First name: ");
            String firstName = scanner.nextLine().trim();

            System.out.print("Last name: ");
            String lastName = scanner.nextLine().trim();

            System.out.print("Password: ");
            String password = scanner.nextLine();

            if (password.isBlank() || password.length() < 8) {
                System.out.println("Password must contain at least 8 characters.");
                return;
            }

            var argon2 = Argon2Factory.create(Argon2Factory.Argon2Types.ARGON2id);
            String hash = argon2.hash(10, 65536, 1, password.toCharArray());

            var manager = new UserAccount(
                    null, email, firstName, lastName, null,
                    UserAccount.Role.MANAGER, true
            );

            userDao.create(manager, hash);
            System.out.println("Manager created.");
        } finally {
            factory.close();
        }
    }
}