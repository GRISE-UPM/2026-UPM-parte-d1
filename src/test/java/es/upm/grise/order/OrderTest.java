package es.upm.grise.order;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.upm.grise.order.exceptions.CannotAddItemsToPlacedOrderException;
import es.upm.grise.order.exceptions.IncorrectItemException;
import es.upm.grise.order.exceptions.NonExistingItemException;

class OrderTest {

    private Order order;

    @BeforeEach
    void setUp() {
        order = new Order();
    }

    private Product product(long id) {
        Product product = mock(Product.class);
        when(product.getId()).thenReturn(id);
        return product;
    }

    private Item item(long productId, int quantity, double price) {
        Item item = mock(Item.class);
        when(item.getProduct()).thenReturn(product(productId));
        when(item.getQuantity()).thenReturn(quantity);
        when(item.getPrice()).thenReturn(price);
        return item;
    }

    @Test
    void constructorStartsWithEmptyItemsAndNullStatus() {
        assertTrue(order.getItems().isEmpty());
        assertNull(order.getStatus());
    }

    @Test
    void addValidItemAddsItAndSetsStatusToUnconfirmed() throws Exception {
        Item item = item(1L, 2, 10.0);

        order.addItem(item);

        assertEquals(1, order.getItems().size());
        assertSame(item, order.getItems().get(0));
        assertEquals(Status.UNCONFIRMED, order.getStatus());
    }

    @Test
    void addItemWithZeroPriceIsAllowed() throws Exception {
        Item item = item(1L, 1, 0.0);

        order.addItem(item);

        assertEquals(1, order.getItems().size());
    }

    @Test
    void addItemWithNegativePriceThrowsIncorrectItemException() {
        Item item = item(1L, 1, -0.01);

        assertThrows(IncorrectItemException.class, () -> order.addItem(item));
        assertTrue(order.getItems().isEmpty());
        assertNull(order.getStatus());
    }

    @Test
    void addItemWithZeroQuantityThrowsIncorrectItemException() {
        Item item = item(1L, 0, 10.0);

        assertThrows(IncorrectItemException.class, () -> order.addItem(item));
        assertTrue(order.getItems().isEmpty());
    }

    @Test
    void addItemWithNegativeQuantityThrowsIncorrectItemException() {
        Item item = item(1L, -1, 10.0);

        assertThrows(IncorrectItemException.class, () -> order.addItem(item));
        assertTrue(order.getItems().isEmpty());
    }

    @Test
    void cannotAddItemWhenOrderIsPlaced() {
        order.setStatus(Status.PLACED);
        Item item = item(1L, 1, 10.0);

        assertThrows(CannotAddItemsToPlacedOrderException.class,
                () -> order.addItem(item));
        assertTrue(order.getItems().isEmpty());
        assertEquals(Status.PLACED, order.getStatus());
    }