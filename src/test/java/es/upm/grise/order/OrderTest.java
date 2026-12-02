package es.upm.grise.order;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OrderTest {

    private Order order;
    private Item item;
    private Product product;

    @BeforeEach
    void setUp() {
        order = new Order();
        item = mock(Item.class);
        product = mock(Product.class);
    }

    // ============ Inicialización ============

    @Test
    public void smokeTest() {}

    @Test
    public void newOrderHasEmptyItemList() {
        assertTrue(order.getItems().isEmpty());
    }

    @Test
    public void newOrderHasNullStatus() {
        assertNull(order.getStatus());
    }

    // ============ addItem: validaciones ============

    @Test
    public void addItemWithNegativePriceThrowsIncorrectItemException() {
        when(item.getPrice()).thenReturn(-1.0);
        when(item.getQuantity()).thenReturn(1);

        assertThrows(IncorrectItemException.class, () -> order.addItem(item));
    }

    @Test
    public void addItemWithZeroPriceIsAccepted() {
        when(item.getPrice()).thenReturn(0.0);
        when(item.getQuantity()).thenReturn(1);
        when(item.getProduct()).thenReturn(product);
        when(product.getId()).thenReturn(1L);

        assertDoesNotThrow(() -> order.addItem(item));
        assertEquals(1, order.getItems().size());
    }

    @Test
    public void addItemWithZeroQuantityThrowsIncorrectItemException() {
        when(item.getPrice()).thenReturn(1.0);
        when(item.getQuantity()).thenReturn(0);

        assertThrows(IncorrectItemException.class, () -> order.addItem(item));
    }

    @Test
    public void addItemWithNegativeQuantityThrowsIncorrectItemException() {
        when(item.getPrice()).thenReturn(1.0);
        when(item.getQuantity()).thenReturn(-3);

        assertThrows(IncorrectItemException.class, () -> order.addItem(item));
    }

    // ============ addItem: estado ============

    @Test
    public void addItemToPlacedOrderThrowsCannotAddItemsToPlacedOrderException() {
        // Forzamos el estado PLACED usando la API pública: añadir un item y colocar el pedido
        Item first = mock(Item.class);
        when(first.getPrice()).thenReturn(1.0);
        when(first.getQuantity()).thenReturn(1);
        when(first.getProduct()).thenReturn(product);
        when(product.getId()).thenReturn(1L);

        order.addItem(first);
        order.setStatus(Status.PLACED);

        Item second = mock(Item.class);
        when(second.getPrice()).thenReturn(1.0);
        when(second.getQuantity()).thenReturn(1);
        when(second.getProduct()).thenReturn(mock(Product.class));
        when(second.getProduct().getId()).thenReturn(2L);

        assertThrows(CannotAddItemsToPlacedOrderException.class,
                () -> order.addItem(second));
    }

    @Test
    public void addFirstItemChangesStatusToUnconfirmed() {
        when(item.getPrice()).thenReturn(1.0);
        when(item.getQuantity()).thenReturn(1);
        when(item.getProduct()).thenReturn(product);
        when(product.getId()).thenReturn(1L);

        order.addItem(item);

        assertEquals(Status.UNCONFIRMED, order.getStatus());
    }

    // ============ addItem: items distintos ============

    @Test
    public void addDifferentItemsIncreasesListSize() {
        Item item1 = mock(Item.class);
        when(item1.getPrice()).thenReturn(1.0);
        when(item1.getQuantity()).thenReturn(1);
        Product p1 = mock(Product.class);
        when(p1.getId()).thenReturn(1L);
        when(item1.getProduct()).thenReturn(p1);

        Item item2 = mock(Item.class);
        when(item2.getPrice()).thenReturn(2.0);
        when(item2.getQuantity()).thenReturn(1);
        Product p2 = mock(Product.class);
        when(p2.getId()).thenReturn(2L);
        when(item2.getProduct()).thenReturn(p2);

        order.addItem(item1);
        order.addItem(item2);

        assertEquals(2, order.getItems().size());
    }

    // ============ addItem: item existente mismo precio ============

    @Test
    public void addExistingItemWithSamePriceIncreasesQuantity() {
        Product p = mock(Product.class);
        when(p.getId()).thenReturn(1L);

        Item existing = mock(Item.class);
        when(existing.getPrice()).thenReturn(5.0);
        when(existing.getQuantity()).thenReturn(2);
        when(existing.getProduct()).thenReturn(p);

        Item newItem = mock(Item.class);
        when(newItem.getPrice()).thenReturn(5.0);
        when(newItem.getQuantity()).thenReturn(3);
        when(newItem.getProduct()).thenReturn(p);

        order.addItem(existing);
        order.addItem(newItem);

        // No se añade un nuevo item a la lista
        assertEquals(1, order.getItems().size());
        // La quantity del item existente se incrementa en 3 (2 + 3 = 5)
        verify(existing).setQuantity(5);
    }

    // ============ addItem: item existente distinto precio ============

    @Test
    public void addExistingItemWithHigherPriceIncreasesQuantityAndUpdatesPrice() {
        Product p = mock(Product.class);
        when(p.getId()).thenReturn(1L);

        Item existing = mock(Item.class);
        when(existing.getPrice()).thenReturn(5.0);
        when(existing.getQuantity()).thenReturn(2);
        when(existing.getProduct()).thenReturn(p);

        Item newItem = mock(Item.class);
        when(newItem.getPrice()).thenReturn(10.0);
        when(newItem.getQuantity()).thenReturn(3);
        when(newItem.getProduct()).thenReturn(p);

        order.addItem(existing);
        order.addItem(newItem);

        assertEquals(1, order.getItems().size());
        verify(existing).setQuantity(5);
        // El price resultante debe ser el más alto (10.0)
        verify(existing).setPrice(10.0);
    }

    @Test
    public void addExistingItemWithLowerPriceIncreasesQuantityAndKeepsHigherPrice() {
        Product p = mock(Product.class);
        when(p.getId()).thenReturn(1L);

        Item existing = mock(Item.class);
        when(existing.getPrice()).thenReturn(10.0);
        when(existing.getQuantity()).thenReturn(2);
        when(existing.getProduct()).thenReturn(p);

        Item newItem = mock(Item.class);
        when(newItem.getPrice()).thenReturn(5.0);
        when(newItem.getQuantity()).thenReturn(3);
        when(newItem.getProduct()).thenReturn(p);

        order.addItem(existing);
        order.addItem(newItem);

        assertEquals(1, order.getItems().size());
        verify(existing).setQuantity(5);
        // El price debe seguir siendo el más alto (10.0); nunca se baja
        verify(existing, never()).setPrice(5.0);
    }

    // ============ removeItem ============

    @Test
    public void removeExistingItemRemovesItFromList() {
        when(item.getPrice()).thenReturn(1.0);
        when(item.getQuantity()).thenReturn(1);
        when(item.getProduct()).thenReturn(product);
        when(product.getId()).thenReturn(1L);

        order.addItem(item);
        order.removeItem(item);

        assertTrue(order.getItems().isEmpty());
    }

    @Test
    public void removeNonExistingItemThrowsNonExistingItemException() {
        assertThrows(NonExistingItemException.class, () -> order.removeItem(item));
    }

    @Test
    public void removingLastItemSetsStatusToNull() {
        when(item.getPrice()).thenReturn(1.0);
        when(item.getQuantity()).thenReturn(1);
        when(item.getProduct()).thenReturn(product);
        when(product.getId()).thenReturn(1L);

        order.addItem(item);
        assertEquals(Status.UNCONFIRMED, order.getStatus());

        order.removeItem(item);

        assertNull(order.getStatus());
    }

    @Test
    public void removingOneOfTwoItemsKeepsStatusUnconfirmed() {
        Product p1 = mock(Product.class);
        when(p1.getId()).thenReturn(1L);
        Item item1 = mock(Item.class);
        when(item1.getPrice()).thenReturn(1.0);
        when(item1.getQuantity()).thenReturn(1);
        when(item1.getProduct()).thenReturn(p1);

        Product p2 = mock(Product.class);
        when(p2.getId()).thenReturn(2L);
        Item item2 = mock(Item.class);
        when(item2.getPrice()).thenReturn(2.0);
        when(item2.getQuantity()).thenReturn(1);
        when(item2.getProduct()).thenReturn(p2);

        order.addItem(item1);
        order.addItem(item2);

        order.removeItem(item1);

        assertEquals(1, order.getItems().size());
        assertEquals(Status.UNCONFIRMED, order.getStatus());
    }
}