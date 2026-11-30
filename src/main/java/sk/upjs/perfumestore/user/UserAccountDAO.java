package sk.upjs.perfumestore.user;

import java.util.List;
import java.util.Optional;

public interface UserAccountDAO {
    Optional<UserAccount> findById(Long id);

    Optional<UserAccount> findByEmail(String email);

    Optional<String> findHashByEmail(String email);

    List<UserAccount> findAll();

    List<UserAccount> findAllByRole(UserAccount.Role role);

    List<UserAccount> findAllActive();

    boolean existsByEmail(String email);

    UserAccount create(UserAccount userAccount, String passwordHash);

    void update(UserAccount userAccount);

    void updatePasswordHash(Long id, String passwordHash);

    void deactive(UserAccount userAccount);

    void active(UserAccount userAccount);
}
