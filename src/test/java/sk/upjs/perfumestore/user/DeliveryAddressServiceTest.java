package sk.upjs.perfumestore.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.perfumestore.exception.BadRequestException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DeliveryAddressServiceTest {

    private static final long USER_ID = 10L;
    private static final DeliveryAddress ADDRESS =
            new DeliveryAddress(1L, USER_ID, "Hlavna 10", "Kosice", "04001", "Slovakia");

    private DeliveryAddressDAO deliveryAddressDAO;
    private DeliveryAddressService service;

    @BeforeEach
    void setUp() {
        deliveryAddressDAO = mock(DeliveryAddressDAO.class);
        service = new DeliveryAddressService(deliveryAddressDAO);
    }

    @Test
    void testFindByUserId() {
        when(deliveryAddressDAO.findByUserId(USER_ID)).thenReturn(List.of(ADDRESS));

        assertEquals(List.of(ADDRESS), service.findByUserId(USER_ID));
        verify(deliveryAddressDAO).findByUserId(USER_ID);
    }

    @Test
    void testFindByUserIdWithNullId() {
        assertThrows(IllegalArgumentException.class, () -> service.findByUserId(null));
        verifyNoInteractions(deliveryAddressDAO);
    }

    @Test
    void testCreate() {
        DeliveryAddress newAddress = ADDRESS.withId(null);
        when(deliveryAddressDAO.findByUserId(USER_ID)).thenReturn(List.of());
        when(deliveryAddressDAO.create(newAddress)).thenReturn(ADDRESS);

        DeliveryAddress saved = service.create(USER_ID, " Hlavna 10 ", " Kosice ", " 04001 ", " Slovakia ");

        assertEquals(ADDRESS, saved);
        verify(deliveryAddressDAO).create(newAddress);
    }

    @Test
    void testCreateWithSimilarAddresses() {
        DeliveryAddress newAddress = ADDRESS.withId(null);
        when(deliveryAddressDAO.findByUserId(USER_ID)).thenReturn(List.of(
                ADDRESS.withStreet("Nova 20"),
                ADDRESS.withCity("Presov"),
                ADDRESS.withCountry("Austria"),
                ADDRESS.withPostalCode("04002")
        ));
        when(deliveryAddressDAO.create(newAddress)).thenReturn(ADDRESS);

        assertEquals(ADDRESS, service.create(USER_ID, "Hlavna 10", "Kosice", "04001", "Slovakia"));
        verify(deliveryAddressDAO).create(newAddress);
    }

    @Test
    void testCreateWithDuplicateAddress() {
        when(deliveryAddressDAO.findByUserId(USER_ID)).thenReturn(List.of(ADDRESS));

        assertThrows(IllegalArgumentException.class,
                () -> service.create(USER_ID, " HLAVNA 10 ", " KOSICE ", " 04001 ", " SLOVAKIA "));
        verify(deliveryAddressDAO, never()).create(any());
    }

    @Test
    void testCreateWithNullUserId() {
        assertThrows(IllegalArgumentException.class,
                () -> service.create(null, "Hlavna 10", "Kosice", "04001", "Slovakia"));
        verifyNoInteractions(deliveryAddressDAO);
    }

    @Test
    void testCreateWithMissingFields() {
        assertThrows(BadRequestException.class, () -> service.create(USER_ID, null, "Kosice", "04001", "Slovakia"));
        assertThrows(BadRequestException.class, () -> service.create(USER_ID, " ", "Kosice", "04001", "Slovakia"));
        assertThrows(BadRequestException.class, () -> service.create(USER_ID, "Hlavna 10", null, "04001", "Slovakia"));
        assertThrows(BadRequestException.class, () -> service.create(USER_ID, "Hlavna 10", " ", "04001", "Slovakia"));
        assertThrows(BadRequestException.class, () -> service.create(USER_ID, "Hlavna 10", "Kosice", null, "Slovakia"));
        assertThrows(BadRequestException.class, () -> service.create(USER_ID, "Hlavna 10", "Kosice", "NO_NUMBER", "Slovakia"));
        assertThrows(BadRequestException.class, () -> service.create(USER_ID, "Hlavna 10", "Kosice", " ", "Slovakia"));
        assertThrows(BadRequestException.class, () -> service.create(USER_ID, "Hlavna 10", "Kosice", "04001", null));
        assertThrows(BadRequestException.class, () -> service.create(USER_ID, "Hlavna 10", "Kosice", "04001", " "));
        verifyNoInteractions(deliveryAddressDAO);
    }

    @Test
    void testDeleteAddress() {
        when(deliveryAddressDAO.isUsedInSaleTransaction(ADDRESS.id())).thenReturn(false);

        service.deleteAddress(ADDRESS);

        verify(deliveryAddressDAO).delete(ADDRESS);
        verify(deliveryAddressDAO, never()).detachFromUser(any());
    }

    @Test
    void testDeleteAddressUsedInOrder() {
        when(deliveryAddressDAO.isUsedInSaleTransaction(ADDRESS.id())).thenReturn(true);

        service.deleteAddress(ADDRESS);

        verify(deliveryAddressDAO).detachFromUser(ADDRESS.id());
        verify(deliveryAddressDAO, never()).delete(any());
    }

    @Test
    void testDeleteAddressWithNullAddress() {
        assertThrows(IllegalArgumentException.class, () -> service.deleteAddress(null));
        verifyNoInteractions(deliveryAddressDAO);
    }
}