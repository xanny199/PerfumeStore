package sk.upjs.perfumestore.user;

import de.mkammerer.argon2.Argon2;
import de.mkammerer.argon2.Argon2Factory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import sk.upjs.perfumestore.exception.BadRequestException;
import sk.upjs.perfumestore.exception.NotFoundException;
import sk.upjs.perfumestore.user.UserAccount.Role;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class UserAccountServiceTest {

    private static final String EMAIL = "anna@example.test";
    private static final String PASSWORD = "test-password";
    private static final String NEW_PASSWORD = "new-password";
    private static final UserAccount CLIENT = new UserAccount(
            1L, EMAIL, "Anna", "Test", null, Role.CLIENT, true);

    private final Argon2 argon2 = Argon2Factory.create(Argon2Factory.Argon2Types.ARGON2id);
    private UserAccountDAO userAccountDAO;
    private UserAccountService service;

    @BeforeEach
    void setUp() {
        userAccountDAO = mock(UserAccountDAO.class);
        service = new UserAccountService(userAccountDAO);
    }

    @Test
    void testLogin() {
        when(userAccountDAO.findByEmail(EMAIL)).thenReturn(Optional.of(CLIENT));
        stubPasswordHash();

        UserAccount result = service.login("  ANNA@EXAMPLE.TEST  ", PASSWORD);

        assertEquals(CLIENT, result);
        verify(userAccountDAO).findByEmail(EMAIL);
        verify(userAccountDAO).findHashByEmail(EMAIL);
    }

    @Test
    void testLoginWithNullCredentials() {
        assertThrows(IllegalArgumentException.class, () -> service.login(null, PASSWORD));
        assertThrows(IllegalArgumentException.class, () -> service.login(EMAIL, null));
        verifyNoInteractions(userAccountDAO);
    }

    @Test
    void testLoginWithBlankCredentials() {
        assertThrows(IllegalArgumentException.class, () -> service.login(" ", PASSWORD));
        assertThrows(IllegalArgumentException.class, () -> service.login(EMAIL, " "));
        verifyNoInteractions(userAccountDAO);
    }

    @Test
    void testLoginWithMissingUser() {
        when(userAccountDAO.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThrows(BadRequestException.class, () -> service.login(EMAIL, PASSWORD));
        verify(userAccountDAO, never()).findHashByEmail(any());
    }

    @Test
    void testLoginWithInactiveUser() {
        when(userAccountDAO.findByEmail(EMAIL)).thenReturn(Optional.of(CLIENT.withIsActive(false)));

        assertThrows(BadRequestException.class, () -> service.login(EMAIL, PASSWORD));
        verify(userAccountDAO, never()).findHashByEmail(any());
    }

    @Test
    void testLoginWithMissingHash() {
        when(userAccountDAO.findByEmail(EMAIL)).thenReturn(Optional.of(CLIENT));
        when(userAccountDAO.findHashByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThrows(BadRequestException.class, () -> service.login(EMAIL, PASSWORD));
    }

    @Test
    void testLoginWithWrongPassword() {
        when(userAccountDAO.findByEmail(EMAIL)).thenReturn(Optional.of(CLIENT));
        stubPasswordHash();

        assertThrows(BadRequestException.class, () -> service.login(EMAIL, "wrong-password"));
    }

    @Test
    void testRegister() {
        UserAccount expected = CLIENT.withId(null).withPhone("+421900123456");
        UserAccount saved = expected.withId(1L);
        when(userAccountDAO.existsByEmail(EMAIL)).thenReturn(false);
        when(userAccountDAO.create(eq(expected), anyString())).thenReturn(saved);

        UserAccount result = service.register(" Anna ", " Test ", " ANNA@EXAMPLE.TEST ",
                " +421900123456 ", PASSWORD);

        assertEquals(saved, result);
        verify(userAccountDAO).existsByEmail(EMAIL);
        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(userAccountDAO).create(eq(expected), hash.capture());
        assertTrue(argon2.verify(hash.getValue(), PASSWORD));
    }

    @Test
    void testRegisterWithMissingFields() {
        assertThrows(IllegalArgumentException.class,
                () -> service.register(null, "Test", EMAIL, null, PASSWORD));
        assertThrows(IllegalArgumentException.class,
                () -> service.register(" ", "Test", EMAIL, null, PASSWORD));
        assertThrows(IllegalArgumentException.class,
                () -> service.register("Anna", null, EMAIL, null, PASSWORD));
        assertThrows(IllegalArgumentException.class,
                () -> service.register("Anna", " ", EMAIL, null, PASSWORD));
        assertThrows(IllegalArgumentException.class,
                () -> service.register("Anna", "Test", null, null, PASSWORD));
        assertThrows(IllegalArgumentException.class,
                () -> service.register("Anna", "Test", " ", null, PASSWORD));
        verifyNoInteractions(userAccountDAO);
    }

    @Test
    void testRegisterWithInvalidPassword() {
        assertThrows(BadRequestException.class,
                () -> service.register("Anna", "Test", EMAIL, null, null));
        assertThrows(BadRequestException.class,
                () -> service.register("Anna", "Test", EMAIL, null, "short"));
        verifyNoInteractions(userAccountDAO);
    }

    @Test
    void testRegisterWithInvalidPhone() {
        assertThrows(BadRequestException.class,
                () -> service.register("Anna", "Test", EMAIL, "NO_PHONE_NUMBER", PASSWORD));
        verifyNoInteractions(userAccountDAO);
    }

    @Test
    void testRegisterWithExistingEmail() {
        when(userAccountDAO.existsByEmail(EMAIL)).thenReturn(true);

        assertThrows(BadRequestException.class,
                () -> service.register("Anna", "Test", " ANNA@EXAMPLE.TEST ", " ", PASSWORD));
        verify(userAccountDAO).existsByEmail(EMAIL);
        verify(userAccountDAO, never()).create(any(), any());
    }

    @Test
    void testUpdateAccountWithMissingUser() {
        assertThrows(IllegalArgumentException.class,
                () -> service.updateAccount(null, "Anna", "Test", null, PASSWORD, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateAccount(CLIENT.withId(null), "Anna", "Test", null, PASSWORD, null, null));
        verifyNoInteractions(userAccountDAO);
    }

    @Test
    void testUpdateAccountWithInvalidName() {
        assertThrows(BadRequestException.class,
                () -> service.updateAccount(CLIENT, null, "Test", null, PASSWORD, null, null));
        assertThrows(BadRequestException.class,
                () -> service.updateAccount(CLIENT, " ", "Test", null, PASSWORD, null, null));
        assertThrows(BadRequestException.class,
                () -> service.updateAccount(CLIENT, "Anna", null, null, PASSWORD, null, null));
        assertThrows(BadRequestException.class,
                () -> service.updateAccount(CLIENT, "Anna", " ", null, PASSWORD, null, null));
        verifyNoInteractions(userAccountDAO);
    }

    @Test
    void testUpdateAccountWithoutChanges() {
        assertEquals(CLIENT, service.updateAccount(CLIENT, " Anna ", "Test", null, null, null, null));
        assertEquals(CLIENT, service.updateAccount(CLIENT, "Anna", "Test", " ", null, " ", " "));
        verifyNoInteractions(userAccountDAO);
    }

    @Test
    void testUpdateAccountWithInvalidNewPassword() {
        assertThrows(BadRequestException.class,
                () -> service.updateAccount(CLIENT, "Anna", "Test", null, PASSWORD, null, NEW_PASSWORD));
        assertThrows(BadRequestException.class,
                () -> service.updateAccount(CLIENT, "Anna", "Test", null, PASSWORD, NEW_PASSWORD, "different"));
        assertThrows(BadRequestException.class,
                () -> service.updateAccount(CLIENT, "Anna", "Test", null, PASSWORD, "short", "short"));
        verifyNoInteractions(userAccountDAO);
    }

    @Test
    void testUpdateAccountWithoutCurrentPassword() {
        assertThrows(BadRequestException.class,
                () -> service.updateAccount(CLIENT, "Eva", "Test", null, null, null, null));
        assertThrows(BadRequestException.class,
                () -> service.updateAccount(CLIENT, "Eva", "Test", null, " ", null, null));
        verifyNoInteractions(userAccountDAO);
    }

    @Test
    void testUpdateAccountWithInvalidPhone() {
        assertThrows(BadRequestException.class,
                () -> service.updateAccount(CLIENT, "Anna", "Test", "NO_PHONE_NUMBER", PASSWORD,  NEW_PASSWORD, NEW_PASSWORD));
        verifyNoInteractions(userAccountDAO);
        verifyNoInteractions(userAccountDAO);
    }

    @Test
    void testUpdateAccountWithMissingHash() {
        when(userAccountDAO.findHashByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> service.updateAccount(CLIENT, "Eva", "Test", null, PASSWORD, null, null));
        verify(userAccountDAO, never()).update(any());
    }

    @Test
    void testUpdateAccountWithWrongCurrentPassword() {
        stubPasswordHash();

        assertThrows(BadRequestException.class,
                () -> service.updateAccount(CLIENT, "Eva", "Test", null, "wrong-password", null, null));
        verify(userAccountDAO, never()).update(any());
    }

    @Test
    void testUpdateAccountWithNewFirstName() {
        stubPasswordHash();
        UserAccount expected = CLIENT.withFirstName("New");

        UserAccount result = service.updateAccount(CLIENT, " New ", "Test", null, PASSWORD, null, null);

        assertEquals(expected, result);
        verify(userAccountDAO).update(expected);
        verify(userAccountDAO, never()).updatePasswordHash(any(), any());
    }

    @Test
    void testUpdateAccountWithNewLastName() {
        stubPasswordHash();
        UserAccount expected = CLIENT.withLastName("New");

        UserAccount result = service.updateAccount(CLIENT, "Anna", " New ", null, PASSWORD, null, null);

        assertEquals(expected, result);
        verify(userAccountDAO).update(expected);
        verify(userAccountDAO, never()).updatePasswordHash(any(), any());
    }

    @Test
    void testUpdateAccountWithNewPhone() {
        stubPasswordHash();
        UserAccount expected = CLIENT.withPhone("+421900123456");

        UserAccount result = service.updateAccount(CLIENT, "Anna", "Test",
                " +421900123456 ", PASSWORD, null, null);

        assertEquals(expected, result);
        verify(userAccountDAO).update(expected);
        verify(userAccountDAO, never()).updatePasswordHash(any(), any());
    }

    @Test
    void testUpdateAccountWithNewPassword() {
        stubPasswordHash();

        UserAccount result = service.updateAccount(CLIENT, "Anna", "Test",
                null, PASSWORD, NEW_PASSWORD, NEW_PASSWORD);

        assertEquals(CLIENT, result);
        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(userAccountDAO).updatePasswordHash(eq(CLIENT.id()), hash.capture());
        assertTrue(argon2.verify(hash.getValue(), NEW_PASSWORD));
    }

    @Test
    void testGetUserAccount() {
        when(userAccountDAO.findById(CLIENT.id())).thenReturn(Optional.of(CLIENT));

        assertEquals(CLIENT, service.getUserAccount(CLIENT.id()));
        verify(userAccountDAO).findById(CLIENT.id());
    }

    @Test
    void testGetUserAccountWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> service.getUserAccount(null));
        assertThrows(IllegalArgumentException.class, () -> service.getUserAccount(0L));
        assertThrows(IllegalArgumentException.class, () -> service.getUserAccount(-1L));
        verifyNoInteractions(userAccountDAO);
    }

    @Test
    void testGetUserAccountWithMissingUser() {
        when(userAccountDAO.findById(CLIENT.id())).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> service.getUserAccount(CLIENT.id()));
    }

    @Test
    void testGetAllEmloyees() {
        UserAccount cashier = CLIENT.withRole(Role.CASHIER);
        when(userAccountDAO.findAllByRole(Role.CASHIER)).thenReturn(List.of(cashier));

        assertEquals(List.of(cashier), service.getAllEmloyees());
        verify(userAccountDAO).findAllByRole(Role.CASHIER);
    }

    @Test
    void testChangeStatusForEmployerWithActiveCashier() {
        UserAccount cashier = CLIENT.withRole(Role.CASHIER);
        when(userAccountDAO.existsByEmail(EMAIL)).thenReturn(true);

        service.changeStatusForEmployer(cashier);

        verify(userAccountDAO).deactive(cashier);
        verify(userAccountDAO, never()).active(any());
    }

    @Test
    void testChangeStatusForEmployerWithInactiveCashier() {
        UserAccount cashier = CLIENT.withRole(Role.CASHIER).withIsActive(false);
        when(userAccountDAO.existsByEmail(EMAIL)).thenReturn(true);

        service.changeStatusForEmployer(cashier);

        verify(userAccountDAO).active(cashier);
        verify(userAccountDAO, never()).deactive(any());
    }

    @Test
    void testChangeStatusForEmployerWithInvalidUser() {
        assertThrows(IllegalArgumentException.class, () -> service.changeStatusForEmployer(null));
        assertThrows(IllegalArgumentException.class, () -> service.changeStatusForEmployer(CLIENT));
        verifyNoInteractions(userAccountDAO);
    }

    @Test
    void testChangeStatusForEmployerWithMissingCashier() {
        UserAccount cashier = CLIENT.withRole(Role.CASHIER);
        when(userAccountDAO.existsByEmail(EMAIL)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> service.changeStatusForEmployer(cashier));
        verify(userAccountDAO, never()).active(any());
        verify(userAccountDAO, never()).deactive(any());
    }

    @Test
    void testCreateEmployeeAccount() {
        UserAccount expected = CLIENT.withId(null).withRole(Role.CASHIER).withPhone("+421900123456");
        UserAccount saved = expected.withId(1L);
        when(userAccountDAO.existsByEmail(EMAIL)).thenReturn(false);
        when(userAccountDAO.create(eq(expected), anyString())).thenReturn(saved);

        UserAccount result = service.createEmployeeAccount(" Anna ", " Test ",
                " ANNA@EXAMPLE.TEST ", " +421900123456 ", PASSWORD);

        assertEquals(saved, result);
        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(userAccountDAO).create(eq(expected), hash.capture());
        assertTrue(argon2.verify(hash.getValue(), PASSWORD));
    }

    @Test
    void testCreateEmployeeAccountWithMissingFields() {
        assertThrows(BadRequestException.class,
                () -> service.createEmployeeAccount(null, "Test", EMAIL, null, PASSWORD));
        assertThrows(BadRequestException.class,
                () -> service.createEmployeeAccount(" ", "Test", EMAIL, null, PASSWORD));
        assertThrows(BadRequestException.class,
                () -> service.createEmployeeAccount("Anna", null, EMAIL, null, PASSWORD));
        assertThrows(BadRequestException.class,
                () -> service.createEmployeeAccount("Anna", " ", EMAIL, null, PASSWORD));
        assertThrows(BadRequestException.class,
                () -> service.createEmployeeAccount("Anna", "Test", null, null, PASSWORD));
        assertThrows(BadRequestException.class,
                () -> service.createEmployeeAccount("Anna", "Test", " ", null, PASSWORD));
        verifyNoInteractions(userAccountDAO);
    }

    @Test
    void testCreateEmployeeAccountWithInvalidPassword() {
        assertThrows(BadRequestException.class,
                () -> service.createEmployeeAccount("Anna", "Test", EMAIL, null, null));
        assertThrows(BadRequestException.class,
                () -> service.createEmployeeAccount("Anna", "Test", EMAIL, null, " "));
        assertThrows(BadRequestException.class,
                () -> service.createEmployeeAccount("Anna", "Test", EMAIL, null, "short"));
        verifyNoInteractions(userAccountDAO);
    }

    @Test
    void testCreateEmployeeAccountWithInvalidPhone() {
        assertThrows(BadRequestException.class,
                () -> service.createEmployeeAccount("Anna", "Test", EMAIL, "NO_PHONE_NUMBER", PASSWORD));
        verifyNoInteractions(userAccountDAO);
    }

    @Test
    void testCreateEmployeeAccountWithExistingEmail() {
        when(userAccountDAO.existsByEmail(EMAIL)).thenReturn(true);

        assertThrows(BadRequestException.class,
                () -> service.createEmployeeAccount("Anna", "Test", EMAIL, " ", PASSWORD));
        verify(userAccountDAO, never()).create(any(), any());
    }

    private void stubPasswordHash() {
        String hash = argon2.hash(2, 4096, 1, PASSWORD.toCharArray());
        when(userAccountDAO.findHashByEmail(EMAIL)).thenReturn(Optional.of(hash));
    }
}