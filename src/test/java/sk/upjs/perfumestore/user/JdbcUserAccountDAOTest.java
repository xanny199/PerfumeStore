package sk.upjs.perfumestore.user;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import sk.upjs.perfumestore.TestFactory;
import sk.upjs.perfumestore.user.UserAccount.Role;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JdbcUserAccountDAOTest {

    private static final String TEST_HASH = "test-hash";
    private static final String MISSING_EMAIL = "missing@example.test";
    private static final Long MISSING_ID = Long.MAX_VALUE;

    private JdbcTemplate jdbcTemplate;
    private UserAccountDAO userDAO;
    private JdbcTransactionManager transactionManager;
    private TransactionStatus transaction;

    @BeforeEach
    void setUp() {
        jdbcTemplate = TestFactory.INSTANCE.getJdbcTemplate();
        userDAO = new JdbcUserAccountDAO(jdbcTemplate);
        transactionManager = new JdbcTransactionManager(jdbcTemplate.getDataSource());
        transaction = transactionManager.getTransaction(new DefaultTransactionDefinition());
    }

    @AfterEach
    void tearDown() {
        if (transaction != null) {
            transactionManager.rollback(transaction);
        }
    }

    @Test
    void testFindById() {
        UserAccount user = addUser("client@example.test", Role.CLIENT, true);

        assertEquals(Optional.of(user), userDAO.findById(user.id()));
        assertTrue(userDAO.findById(MISSING_ID).isEmpty());
    }

    @Test
    void testFindByIdWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> userDAO.findById(null));
        assertThrows(IllegalArgumentException.class, () -> userDAO.findById(0L));
        assertThrows(IllegalArgumentException.class, () -> userDAO.findById(-1L));
    }

    @Test
    void testFindByEmail() {
        UserAccount user = addUser("client@example.test", Role.CLIENT, true);

        assertEquals(Optional.of(user), userDAO.findByEmail(user.email()));
        assertTrue(userDAO.findByEmail(MISSING_EMAIL).isEmpty());
    }

    @Test
    void testFindByEmailWithInvalidEmail() {
        assertThrows(IllegalArgumentException.class, () -> userDAO.findByEmail(null));
        assertThrows(IllegalArgumentException.class, () -> userDAO.findByEmail(" "));
    }

    @Test
    void testFindHashByEmail() {
        UserAccount user = addUser("client@example.test", Role.CLIENT, true);

        assertEquals(Optional.of(TEST_HASH), userDAO.findHashByEmail(user.email()));
        assertTrue(userDAO.findHashByEmail(MISSING_EMAIL).isEmpty());
    }

    @Test
    void testFindHashByEmailWithInvalidEmail() {
        assertThrows(IllegalArgumentException.class, () -> userDAO.findHashByEmail(null));
        assertThrows(IllegalArgumentException.class, () -> userDAO.findHashByEmail(" "));
    }

    @Test
    void testFindAll() {
        UserAccount active = addUser("active@example.test", Role.CLIENT, true);
        UserAccount inactive = addUser("inactive@example.test", Role.CASHIER, false);

        List<UserAccount> users = userDAO.findAll();

        assertTrue(users.contains(active));
        assertTrue(users.contains(inactive));
    }

    @Test
    void testFindAllByRole() {
        UserAccount cashier = addUser("cashier@example.test", Role.CASHIER, true);
        UserAccount client = addUser("client@example.test", Role.CLIENT, true);

        List<UserAccount> users = userDAO.findAllByRole(Role.CASHIER);

        assertTrue(users.contains(cashier));
        assertFalse(users.contains(client));
    }

    @Test
    void testFindAllByRoleWithNullRole() {
        assertThrows(IllegalArgumentException.class, () -> userDAO.findAllByRole(null));
    }

    @Test
    void testFindAllActive() {
        UserAccount active = addUser("active@example.test", Role.CLIENT, true);
        UserAccount inactive = addUser("inactive@example.test", Role.CLIENT, false);

        List<UserAccount> users = userDAO.findAllActive();

        assertTrue(users.contains(active));
        assertFalse(users.contains(inactive));
    }

    @Test
    void testExistsByEmail() {
        UserAccount user = addUser("client@example.test", Role.CLIENT, true);

        assertTrue(userDAO.existsByEmail(user.email()));
        assertFalse(userDAO.existsByEmail(MISSING_EMAIL));
    }

    @Test
    void testExistsByEmailWithInvalidEmail() {
        assertThrows(IllegalArgumentException.class, () -> userDAO.existsByEmail(null));
        assertThrows(IllegalArgumentException.class, () -> userDAO.existsByEmail(" "));
    }

    @Test
    void testCreate() {
        UserAccount user = newUser();

        UserAccount saved = userDAO.create(user, TEST_HASH);

        assertNotNull(saved.id());
        assertEquals(user.withId(saved.id()), saved);
        assertEquals(Optional.of(TEST_HASH), userDAO.findHashByEmail(user.email()));
    }

    @Test
    void testCreateWithNullUser() {
        assertThrows(IllegalArgumentException.class, () -> userDAO.create(null, TEST_HASH));
    }

    @Test
    void testCreateWithId() {
        UserAccount user = newUser().withId(1L);

        assertThrows(IllegalArgumentException.class, () -> userDAO.create(user, TEST_HASH));
    }

    @Test
    void testCreateWithInvalidData() {
        assertThrows(IllegalArgumentException.class, () -> userDAO.create(null, TEST_HASH));
        for (UserAccount invalid : invalidUsers(newUser())) {
            assertThrows(IllegalArgumentException.class, () -> userDAO.create(invalid, TEST_HASH));
        }
    }

    @Test
    void testCreateWithInvalidHash() {
        UserAccount user = newUser();

        assertThrows(IllegalArgumentException.class, () -> userDAO.create(user, null));
        assertThrows(IllegalArgumentException.class, () -> userDAO.create(user, " "));
    }

    @Test
    void testUpdate() {
        UserAccount user = addUser("client@example.test", Role.CLIENT, true);
        UserAccount updated = new UserAccount(
                user.id(), "updated@example.test", "Eva", "New", "+421900123456", Role.CASHIER, false);

        userDAO.update(updated);

        assertEquals(Optional.of(updated), userDAO.findById(user.id()));
    }

    @Test
    void testUpdateWithInvalidId() {
        UserAccount user = newUser();

        assertThrows(IllegalArgumentException.class, () -> userDAO.update(null));
        assertThrows(IllegalArgumentException.class, () -> userDAO.update(user));
        assertThrows(IllegalArgumentException.class, () -> userDAO.update(user.withId(0L)));
        assertThrows(IllegalArgumentException.class, () -> userDAO.update(user.withId(-1L)));
    }

    @Test
    void testUpdateWithInvalidData() {
        UserAccount user = addUser("client@example.test", Role.CLIENT, true);

        assertThrows(IllegalArgumentException.class, () -> userDAO.update(null));
        for (UserAccount invalid : invalidUsers(user)) {
            assertThrows(IllegalArgumentException.class, () -> userDAO.update(invalid));
        }
        assertEquals(Optional.of(user), userDAO.findById(user.id()));
    }

    @Test
    void testUpdateForMissingUser() {
        UserAccount user = newUser().withId(MISSING_ID);

        assertThrowsExactly(RuntimeException.class, () -> userDAO.update(user));
    }

    @Test
    void testUpdatePasswordHash() {
        UserAccount user = addUser("client@example.test", Role.CLIENT, true);

        userDAO.updatePasswordHash(user.id(), "new-test-hash");

        assertEquals(Optional.of("new-test-hash"), userDAO.findHashByEmail(user.email()));
    }

    @Test
    void testUpdatePasswordHashWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> userDAO.updatePasswordHash(null, TEST_HASH));
        assertThrows(IllegalArgumentException.class, () -> userDAO.updatePasswordHash(0L, TEST_HASH));
        assertThrows(IllegalArgumentException.class, () -> userDAO.updatePasswordHash(-1L, TEST_HASH));
    }

    @Test
    void testUpdatePasswordHashWithInvalidHash() {
        UserAccount user = addUser("client@example.test", Role.CLIENT, true);

        assertThrows(IllegalArgumentException.class, () -> userDAO.updatePasswordHash(user.id(), null));
        assertThrows(IllegalArgumentException.class, () -> userDAO.updatePasswordHash(user.id(), " "));
        assertEquals(Optional.of(TEST_HASH), userDAO.findHashByEmail(user.email()));
    }

    @Test
    void testUpdatePasswordHashForMissingUser() {
        assertThrowsExactly(RuntimeException.class, () -> userDAO.updatePasswordHash(MISSING_ID, TEST_HASH));
    }

    @Test
    void testDeactive() {
        UserAccount user = addUser("client@example.test", Role.CLIENT, true);

        userDAO.deactive(user);

        assertFalse(userDAO.findById(user.id()).orElseThrow().isActive());
    }

    @Test
    void testDeactiveWithInvalidId() {
        UserAccount user = newUser();

        assertThrows(IllegalArgumentException.class, () -> userDAO.deactive(null));
        assertThrows(IllegalArgumentException.class, () -> userDAO.deactive(user));
        assertThrows(IllegalArgumentException.class, () -> userDAO.deactive(user.withId(0L)));
        assertThrows(IllegalArgumentException.class, () -> userDAO.deactive(user.withId(-1L)));
    }

    @Test
    void testDeactiveForMissingUser() {
        UserAccount user = newUser().withId(MISSING_ID);

        assertThrows(NoSuchElementException.class, () -> userDAO.deactive(user));
    }

    @Test
    void testActive() {
        UserAccount user = addUser("client@example.test", Role.CLIENT, false);

        userDAO.active(user);

        assertTrue(userDAO.findById(user.id()).orElseThrow().isActive());
    }

    @Test
    void testActiveWithInvalidId() {
        UserAccount user = newUser();

        assertThrows(IllegalArgumentException.class, () -> userDAO.active(null));
        assertThrows(IllegalArgumentException.class, () -> userDAO.active(user));
        assertThrows(IllegalArgumentException.class, () -> userDAO.active(user.withId(0L)));
        assertThrows(IllegalArgumentException.class, () -> userDAO.active(user.withId(-1L)));
    }

    @Test
    void testActiveForMissingUser() {
        UserAccount user = newUser().withId(MISSING_ID);

        assertThrows(NoSuchElementException.class, () -> userDAO.active(user));
    }

    private UserAccount newUser() {
        return new UserAccount(null, "client@example.test", "Anna", "Test", null, Role.CLIENT, true);
    }

    private List<UserAccount> invalidUsers(UserAccount user) {
        return List.of(
                user.withEmail(null),
                user.withEmail(" "),
                user.withFirstName(null),
                user.withFirstName(" "),
                user.withLastName(null),
                user.withLastName(" "),
                user.withRole(null)
        );
    }

    private UserAccount addUser(String email, Role role, boolean active) {
        Long id = jdbcTemplate.queryForObject("""
                INSERT INTO user_account
                    (email, password_hash, first_name, last_name, role, is_active)
                VALUES (?, ?, ?, ?, CAST(? AS user_role), ?)
                RETURNING id
                """, Long.class, email, TEST_HASH, "Anna", "Test", role.name(), active);

        return new UserAccount(id, email, "Anna", "Test", null, role, active);
    }
}