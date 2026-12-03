package sk.upjs.perfumestore.user;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import sk.upjs.perfumestore.TestFactory;
import sk.upjs.perfumestore.exception.NotFoundException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JdbcDeliveryAddressDAOTest {

    private static final Long MISSING_ID = Long.MAX_VALUE;

    private JdbcTemplate jdbcTemplate;
    private DeliveryAddressDAO addressDAO;
    private JdbcTransactionManager transactionManager;
    private TransactionStatus transaction;

    @BeforeEach
    void setUp() {
        jdbcTemplate = TestFactory.INSTANCE.getJdbcTemplate();
        addressDAO = new JdbcDeliveryAddressDAO(jdbcTemplate);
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
    void testFindAll() {
        DeliveryAddress first = addAddress(addUser("first@example.test"));
        DeliveryAddress second = addAddress(addUser("second@example.test"));

        List<DeliveryAddress> addresses = addressDAO.findAll();

        assertTrue(addresses.contains(first));
        assertTrue(addresses.contains(second));
    }

    @Test
    void testFindById() {
        DeliveryAddress address = addAddress(addUser("client@example.test"));

        assertEquals(Optional.of(address), addressDAO.findById(address.id()));
        assertTrue(addressDAO.findById(MISSING_ID).isEmpty());
    }

    @Test
    void testFindByIdWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> addressDAO.findById(null));
        assertThrows(IllegalArgumentException.class, () -> addressDAO.findById(0L));
        assertThrows(IllegalArgumentException.class, () -> addressDAO.findById(-1L));
    }

    @Test
    void testFindByUserId() {
        Long firstUser = addUser("first@example.test");
        DeliveryAddress address = addAddress(firstUser);
        addAddress(addUser("second@example.test"));

        assertEquals(List.of(address), addressDAO.findByUserId(firstUser));
        assertTrue(addressDAO.findByUserId(MISSING_ID).isEmpty());
    }

    @Test
    void testFindByUserIdWithInvalidUserId() {
        assertThrows(IllegalArgumentException.class, () -> addressDAO.findByUserId(null));
        assertThrows(IllegalArgumentException.class, () -> addressDAO.findByUserId(0L));
        assertThrows(IllegalArgumentException.class, () -> addressDAO.findByUserId(-1L));
    }

    @Test
    void testCreate() {
        DeliveryAddress address = newAddress(addUser("client@example.test"));

        DeliveryAddress saved = addressDAO.create(address);

        assertNotNull(saved.id());
        assertEquals(address.withId(saved.id()), saved);
    }

    @Test
    void testCreateWithNullAddress() {
        assertThrows(IllegalArgumentException.class, () -> addressDAO.create(null));
    }

    @Test
    void testCreateWithId() {
        DeliveryAddress address = newAddress(1L).withId(1L);

        assertThrows(IllegalArgumentException.class, () -> addressDAO.create(address));
    }

    @Test
    void testCreateWithInvalidData() {
        DeliveryAddress address = newAddress(addUser("client@example.test"));

        for (DeliveryAddress invalid : invalidAddresses(address)) {
            assertThrows(IllegalArgumentException.class, () -> addressDAO.create(invalid));
        }
    }

    @Test
    void testUpdate() {
        DeliveryAddress address = addAddress(addUser("client@example.test"));
        DeliveryAddress updated = new DeliveryAddress(
                address.id(), address.userId(), "Nova 20", "Presov", "08001", "Slovakia");

        addressDAO.update(updated);

        assertEquals(Optional.of(updated), addressDAO.findById(address.id()));
    }

    @Test
    void testUpdateWithInvalidId() {
        DeliveryAddress address = newAddress(1L);

        assertThrows(IllegalArgumentException.class, () -> addressDAO.update(null));
        assertThrows(IllegalArgumentException.class, () -> addressDAO.update(address));
        assertThrows(IllegalArgumentException.class, () -> addressDAO.update(address.withId(0L)));
        assertThrows(IllegalArgumentException.class, () -> addressDAO.update(address.withId(-1L)));
    }

    @Test
    void testUpdateWithInvalidData() {
        DeliveryAddress address = addAddress(addUser("client@example.test"));

        for (DeliveryAddress invalid : invalidAddresses(address)) {
            assertThrows(IllegalArgumentException.class, () -> addressDAO.update(invalid));
        }
        assertEquals(Optional.of(address), addressDAO.findById(address.id()));
    }

    @Test
    void testUpdateForMissingAddress() {
        DeliveryAddress address = newAddress(addUser("client@example.test")).withId(MISSING_ID);

        assertThrows(NotFoundException.class, () -> addressDAO.update(address));
    }

    @Test
    void testExistsById() {
        DeliveryAddress address = addAddress(addUser("client@example.test"));

        assertTrue(addressDAO.existsById(address.id()));
        assertFalse(addressDAO.existsById(MISSING_ID));
    }

    @Test
    void testExistsByIdWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> addressDAO.existsById(null));
        assertThrows(IllegalArgumentException.class, () -> addressDAO.existsById(0L));
        assertThrows(IllegalArgumentException.class, () -> addressDAO.existsById(-1L));
    }

    @Test
    void testIsUsedInSaleTransaction() {
        Long userId = addUser("client@example.test");
        DeliveryAddress used = addAddress(userId);
        DeliveryAddress unused = addAddress(userId);
        addOrder(used);

        assertTrue(addressDAO.isUsedInSaleTransaction(used.id()));
        assertFalse(addressDAO.isUsedInSaleTransaction(unused.id()));
    }

    @Test
    void testDetachFromUser() {
        DeliveryAddress address = addAddress(addUser("client@example.test"));
        addOrder(address);

        addressDAO.detachFromUser(address.id());

        Long userId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM delivery_address WHERE id = ?", Long.class, address.id());
        assertNull(userId);
        assertTrue(addressDAO.isUsedInSaleTransaction(address.id()));
    }

    @Test
    void testDetachFromUserForMissingAddress() {
        assertThrows(NotFoundException.class, () -> addressDAO.detachFromUser(MISSING_ID));
    }

    @Test
    void testFindByIdForDetachedAddress() {
        DeliveryAddress address = addAddress(null);

        DeliveryAddress found = addressDAO.findById(address.id()).orElseThrow();

        assertNull(found.userId());
    }

    @Test
    void testDelete() {
        Long userId = addUser("client@example.test");
        DeliveryAddress address = addAddress(userId);
        DeliveryAddress other = addAddress(userId);

        addressDAO.delete(address);

        assertTrue(addressDAO.findById(address.id()).isEmpty());
        assertEquals(Optional.of(other), addressDAO.findById(other.id()));
    }

    @Test
    void testDeleteWithInvalidId() {
        DeliveryAddress address = newAddress(1L);

        assertThrows(IllegalArgumentException.class, () -> addressDAO.delete(null));
        assertThrows(IllegalArgumentException.class, () -> addressDAO.delete(address));
        assertThrows(IllegalArgumentException.class, () -> addressDAO.delete(address.withId(0L)));
        assertThrows(IllegalArgumentException.class, () -> addressDAO.delete(address.withId(-1L)));
    }

    @Test
    void testDeleteForMissingAddress() {
        DeliveryAddress address = newAddress(1L).withId(MISSING_ID);
        assertThrows(NotFoundException.class, () -> addressDAO.delete(address));
    }

    private List<DeliveryAddress> invalidAddresses(DeliveryAddress address) {
        return List.of(
                address.withUserId(null),
                address.withUserId(0L),
                address.withUserId(-1L),
                address.withStreet(null),
                address.withStreet(" "),
                address.withCity(null),
                address.withCity(" "),
                address.withPostalCode(null),
                address.withPostalCode(" "),
                address.withCountry(null),
                address.withCountry(" ")
        );
    }

    private Long addUser(String email) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO user_account (email, password_hash, first_name, last_name, role)
                VALUES (?, ?, ?, ?, CAST(? AS user_role))
                RETURNING id
                """, Long.class, email, "test-hash", "Anna", "Test", "CLIENT");
    }

    private DeliveryAddress addAddress(Long userId) {
        DeliveryAddress address = newAddress(userId);
        Long id = jdbcTemplate.queryForObject("""
                INSERT INTO delivery_address (user_id, street, city, postal_code, country)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """, Long.class, address.userId(), address.street(), address.city(),
                address.postalCode(), address.country());
        return address.withId(id);
    }

    private DeliveryAddress newAddress(Long userId) {
        return new DeliveryAddress(null, userId, "Hlavna 10", "Kosice", "04001", "Slovakia");
    }

    private void addOrder(DeliveryAddress address) {
        jdbcTemplate.update("""
                INSERT INTO sale_transaction
                    (customer_id, delivery_address_id, transaction_type, status, total_price)
                VALUES (?, ?, CAST(? AS transaction_type), CAST(? AS order_status), ?)
                """, address.userId(), address.id(), "ONLINE_ORDER", "COMPLETED", 25.00);
    }
}