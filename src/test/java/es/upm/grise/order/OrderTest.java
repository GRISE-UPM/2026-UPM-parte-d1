package es.upm.grise.order;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;

import es.upm.grise.order.exceptions.CannotAddItemsToPlacedOrderException;
import es.upm.grise.order.exceptions.IncorrectItemException;
import es.upm.grise.order.exceptions.NonExistingItemException;

class OrderTest {

    @Test
    void constructorCreatesEmptyOrder() {
        Order order = new Order();

        assertNotNull(order.getItems());
        assertTrue(order.getItems().isEmpty());
        assertNull(order.getStatus());
    }

    @Test
    void addFirstItemChangesStatusToUnconfirmed()
            throws CannotAddItemsToPlacedOrderException, IncorrectItemException {

        Order order = new Order();

        Product product = mock(Product.class);
        when(product.getId()).thenReturn(1L);

        Item item = mock(Item.class);
        when(item.getProduct()).thenReturn(product);
        when(item.getPrice()).thenReturn(10.0);
        when(item.getQuantity()).thenReturn(2);

        order.addItem(item);

        assertEquals(1, order.getItems().size());
        assertEquals(Status.UNCONFIRMED, order.getStatus());
    }

    @Test
    void addItemToPlacedOrderThrowsException() {
        Order order = new Order();
        order.setStatus(Status.PLACED);

        Product product = mock(Product.class);
        when(product.getId()).thenReturn(1L);

        Item item = mock(Item.class);
        when(item.getProduct()).thenReturn(product);
        when(item.getPrice()).thenReturn(10.0);
        when(item.getQuantity()).thenReturn(1);

        assertThrows(
                CannotAddItemsToPlacedOrderException.class,
                () -> order.addItem(item));
    }

    @Test
    void addItemWithNegativePriceThrowsException() {
        Order order = new Order();

        Product product = mock(Product.class);
        when(product.getId()).thenReturn(1L);

        Item item = mock(Item.class);
        when(item.getProduct()).thenReturn(product);
        when(item.getPrice()).thenReturn(-1.0);
        when(item.getQuantity()).thenReturn(1);

        assertThrows(
                IncorrectItemException.class,
                () -> order.addItem(item));
    }

    @Test
    void addItemWithZeroQuantityThrowsException() {
        Order order = new Order();

        Product product = mock(Product.class);
        when(product.getId()).thenReturn(1L);

        Item item = mock(Item.class);
        when(item.getProduct()).thenReturn(product);
        when(item.getPrice()).thenReturn(10.0);
        when(item.getQuantity()).thenReturn(0);

        assertThrows(
                IncorrectItemException.class,
                () -> order.addItem(item));
    }

    @Test
    void addItemWithNegativeQuantityThrowsException() {
        Order order = new Order();

        Product product = mock(Product.class);
        when(product.getId()).thenReturn(1L);

        Item item = mock(Item.class);
        when(item.getProduct()).thenReturn(product);
        when(item.getPrice()).thenReturn(10.0);
        when(item.getQuantity()).thenReturn(-3);

        assertThrows(
                IncorrectItemException.class,
                () -> order.addItem(item));
    }

    @Test
    void addExistingItemWithSamePriceIncreasesQuantity()
            throws CannotAddItemsToPlacedOrderException, IncorrectItemException {

        Order order = new Order();

        Product product = mock(Product.class);
        when(product.getId()).thenReturn(1L);

        Item existing = mock(Item.class);

        when(existing.getProduct()).thenReturn(product);
        when(existing.getPrice()).thenReturn(10.0);
        when(existing.getQuantity()).thenReturn(2);

        order.addItem(existing);

        Item newItem = mock(Item.class);
        when(newItem.getProduct()).thenReturn(product);
        when(newItem.getPrice()).thenReturn(10.0);
        when(newItem.getQuantity()).thenReturn(3);

        order.addItem(newItem);

        assertEquals(1, order.getItems().size());
        verify(existing).setQuantity(5);
        verify(existing, never()).setPrice(anyDouble());
    }

    @Test
    void addExistingItemWithDifferentPriceIncreasesQuantityAndKeepsHighestPrice()
            throws CannotAddItemsToPlacedOrderException, IncorrectItemException {

        Order order = new Order();

        Product product = mock(Product.class);
        when(product.getId()).thenReturn(1L);

        Item existing = mock(Item.class);
        when(existing.getProduct()).thenReturn(product);
        when(existing.getPrice()).thenReturn(10.0);
        when(existing.getQuantity()).thenReturn(2);

        order.addItem(existing);

        Item newItem = mock(Item.class);
        when(newItem.getProduct()).thenReturn(product);
        when(newItem.getPrice()).thenReturn(15.0);
        when(newItem.getQuantity()).thenReturn(3);

        order.addItem(newItem);

        assertEquals(1, order.getItems().size());
        verify(existing).setQuantity(5);
        verify(existing).setPrice(15.0);
    }

    @Test
    void removeExistingItem()
            throws CannotAddItemsToPlacedOrderException,
                   IncorrectItemException,
                   NonExistingItemException {

        Order order = new Order();

        Product product = mock(Product.class);
        when(product.getId()).thenReturn(1L);

        Item item = mock(Item.class);
        when(item.getProduct()).thenReturn(product);
        when(item.getPrice()).thenReturn(10.0);
        when(item.getQuantity()).thenReturn(1);

        order.addItem(item);

        order.removeItem(item);

        assertTrue(order.getItems().isEmpty());
    }

    @Test
    void removeNonExistingItemThrowsException() {
        Order order = new Order();

        Product product = mock(Product.class);
        when(product.getId()).thenReturn(1L);

        Item item = mock(Item.class);
        when(item.getProduct()).thenReturn(product);

        assertThrows(
                NonExistingItemException.class,
                () -> order.removeItem(item));
    }

    @Test
    void removeLastItemSetsStatusToNull()
            throws CannotAddItemsToPlacedOrderException,
                   IncorrectItemException,
                   NonExistingItemException {

        Order order = new Order();

        Product product = mock(Product.class);
        when(product.getId()).thenReturn(1L);

        Item item = mock(Item.class);
        when(item.getProduct()).thenReturn(product);
        when(item.getPrice()).thenReturn(20.0);
        when(item.getQuantity()).thenReturn(2);

        order.addItem(item);

        assertEquals(Status.UNCONFIRMED, order.getStatus());

        order.removeItem(item);

        assertNull(order.getStatus());
    }
}