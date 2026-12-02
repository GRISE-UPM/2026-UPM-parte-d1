package es.upm.grise.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;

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

    @Test
    void constructorCreatesAnEmptyOrderWithNullStatus() {
        assertNotNull(order.getItems());
        assertTrue(order.getItems().isEmpty());
        assertNull(order.getStatus());
    }

    @Test
    void ordersHaveIndependentItemLists() throws Exception {
        Order other = new Order();
        assertNotSame(order.getItems(), other.getItems());
        order.addItem(item(1L, 1, 10.0));
        assertTrue(other.getItems().isEmpty());
        assertNull(other.getStatus());
    }

    @Test
    void addItemStoresTheFirstItemAndSetsUnconfirmedStatus() throws Exception {
        Item first = item(1L, 2, 10.50);
        order.addItem(first);
        assertEquals(Arrays.asList(first), order.getItems());
        assertSame(first, order.getItems().get(0));
        assertEquals(2, first.getQuantity());
        assertEquals(10.50, first.getPrice());
        assertEquals(Status.UNCONFIRMED, order.getStatus());
    }

    @Test
    void addItemKeepsDifferentProductsSeparateEvenWhenPricesMatch() throws Exception {
        Item first = item(1L, 2, 10.0);
        Item second = item(2L, 3, 10.0);
        order.addItem(first);
        order.addItem(second);
        assertEquals(Arrays.asList(first, second), order.getItems());
        assertEquals(2, first.getQuantity());
        assertEquals(3, second.getQuantity());
        assertEquals(Status.UNCONFIRMED, order.getStatus());
    }

    @Test
    void addItemAcceptsZeroPriceAndQuantityOne() throws Exception {
        Item free = item(1L, 1, 0.0);
        order.addItem(free);
        assertSame(free, order.getItems().get(0));
        assertEquals(0.0, free.getPrice());
        assertEquals(1, free.getQuantity());
        assertEquals(Status.UNCONFIRMED, order.getStatus());
    }

    @Test
    void addItemRejectsNegativePricesWithoutChangingAnEmptyOrder() {
        for (double price : new double[] { -Double.MIN_VALUE, -0.01, -100.0 }) {
            assertThrows(IncorrectItemException.class, () -> order.addItem(item(1L, 1, price)));
            assertTrue(order.getItems().isEmpty());
            assertNull(order.getStatus());
        }
    }

    @Test
    void addItemRejectsZeroAndNegativeQuantitiesWithoutChangingAnEmptyOrder() {
        for (int quantity : new int[] { 0, -1, Integer.MIN_VALUE }) {
            assertThrows(IncorrectItemException.class, () -> order.addItem(item(1L, quantity, 10.0)));
            assertTrue(order.getItems().isEmpty());
            assertNull(order.getStatus());
        }
    }

    @Test
    void addItemRejectsInvalidNewProductsWithoutChangingExistingItems() throws Exception {
        Item existing = item(1L, 2, 10.0);
        order.addItem(existing);
        for (Item invalid : new Item[] { item(2L, 1, -0.01), item(2L, 0, 20.0), item(2L, -1, 20.0) }) {
            assertThrows(IncorrectItemException.class, () -> order.addItem(invalid));
            assertEquals(Arrays.asList(existing), order.getItems());
            assertEquals(2, existing.getQuantity());
            assertEquals(10.0, existing.getPrice());
            assertEquals(Status.UNCONFIRMED, order.getStatus());
        }
    }

    @Test
    void addItemValidatesDuplicatesBeforeMergingThem() throws Exception {
        Item existing = item(1L, 2, 10.0);
        order.addItem(existing);
        for (Item invalid : new Item[] { item(1L, 3, -0.01), item(1L, 0, 20.0), item(1L, -1, 20.0) }) {
            assertThrows(IncorrectItemException.class, () -> order.addItem(invalid));
            assertEquals(Arrays.asList(existing), order.getItems());
            assertEquals(2, existing.getQuantity());
            assertEquals(10.0, existing.getPrice());
            assertEquals(Status.UNCONFIRMED, order.getStatus());
        }
    }

    @Test
    void addItemMergesDistinctObjectsWithTheSameProductIdAndPrice() throws Exception {
        Item existing = item(1000L, 2, 10.0);
        Item incoming = item(1000L, 3, 10.0);
        assertNotSame(existing.getProduct(), incoming.getProduct());
        order.addItem(existing);
        order.addItem(incoming);
        assertEquals(Arrays.asList(existing), order.getItems());
        assertSame(existing, order.getItems().get(0));
        assertEquals(5, existing.getQuantity());
        assertEquals(10.0, existing.getPrice());
        assertEquals(3, incoming.getQuantity());
        assertEquals(10.0, incoming.getPrice());
        assertEquals(Status.UNCONFIRMED, order.getStatus());
    }

    @Test
    void addItemUsesTheHigherIncomingPriceForADuplicate() throws Exception {
        Item existing = item(1L, 2, 10.0);
        Item incoming = item(1L, 3, 12.50);
        order.addItem(existing);
        order.addItem(incoming);
        assertEquals(Arrays.asList(existing), order.getItems());
        assertEquals(5, existing.getQuantity());
        assertEquals(12.50, existing.getPrice());
        assertEquals(3, incoming.getQuantity());
        assertEquals(12.50, incoming.getPrice());
        assertEquals(Status.UNCONFIRMED, order.getStatus());
    }

    @Test
    void addItemKeepsTheHigherExistingPriceForADuplicate() throws Exception {
        Item existing = item(1L, 2, 12.50);
        Item incoming = item(1L, 3, 10.0);
        order.addItem(existing);
        order.addItem(incoming);
        assertEquals(Arrays.asList(existing), order.getItems());
        assertEquals(5, existing.getQuantity());
        assertEquals(12.50, existing.getPrice());
        assertEquals(3, incoming.getQuantity());
        assertEquals(10.0, incoming.getPrice());
    }

    @Test
    void addItemMergesAFreeProductWithAPaidOffer() throws Exception {
        Item existing = item(1L, 1, 0.0);
        order.addItem(existing);
        order.addItem(item(1L, 1, 5.0));
        order.addItem(item(1L, 1, 0.0));
        assertEquals(Arrays.asList(existing), order.getItems());
        assertEquals(3, existing.getQuantity());
        assertEquals(5.0, existing.getPrice());
    }

    @Test
    void addItemAccumulatesSeveralOffersAndKeepsTheMaximumPrice() throws Exception {
        Item existing = item(1L, 2, 10.0);
        order.addItem(existing);
        order.addItem(item(1L, 3, 10.0));
        order.addItem(item(1L, 4, 20.0));
        order.addItem(item(1L, 5, 15.0));
        assertEquals(Arrays.asList(existing), order.getItems());
        assertEquals(14, existing.getQuantity());
        assertEquals(20.0, existing.getPrice());
        assertEquals(Status.UNCONFIRMED, order.getStatus());
    }

    @Test
    void addItemFindsADuplicateAfterOtherProductsAndOnlyChangesThatItem() throws Exception {
        Item first = item(1L, 2, 30.0);
        Item second = item(2L, 3, 10.0);
        Item third = item(3L, 4, 40.0);
        order.addItem(first);
        order.addItem(second);
        order.addItem(third);
        order.addItem(item(2L, 5, 20.0));
        assertEquals(Arrays.asList(first, second, third), order.getItems());
        assertEquals(2, first.getQuantity());
        assertEquals(30.0, first.getPrice());
        assertEquals(8, second.getQuantity());
        assertEquals(20.0, second.getPrice());
        assertEquals(4, third.getQuantity());
        assertEquals(40.0, third.getPrice());
    }

    @Test
    void addItemComparesTheEntireLongProductId() throws Exception {
        Item first = item(1L, 1, 10.0);
        Item second = item(1L + (1L << 32), 2, 10.0);
        order.addItem(first);
        order.addItem(second);
        assertEquals(Arrays.asList(first, second), order.getItems());
        assertEquals(1, first.getQuantity());
        assertEquals(2, second.getQuantity());
    }

    @Test
    void addItemRejectsNewProductsOnceTheOrderIsPlaced() throws Exception {
        Item existing = item(1L, 2, 10.0);
        order.addItem(existing);
        order.setStatus(Status.PLACED);
        assertThrows(CannotAddItemsToPlacedOrderException.class, () -> order.addItem(item(2L, 1, 20.0)));
        assertEquals(Arrays.asList(existing), order.getItems());
        assertEquals(2, existing.getQuantity());
        assertEquals(10.0, existing.getPrice());
        assertEquals(Status.PLACED, order.getStatus());
    }

    @Test
    void addItemRejectsDuplicatesOnceTheOrderIsPlaced() throws Exception {
        Item existing = item(1L, 2, 10.0);
        order.addItem(existing);
        order.setStatus(Status.PLACED);
        assertThrows(CannotAddItemsToPlacedOrderException.class, () -> order.addItem(item(1L, 3, 20.0)));
        assertEquals(Arrays.asList(existing), order.getItems());
        assertEquals(2, existing.getQuantity());
        assertEquals(10.0, existing.getPrice());
        assertEquals(Status.PLACED, order.getStatus());
    }

    @Test
    void addItemRejectsInvalidItemsOnPlacedOrdersWithThePlacedOrderException() throws Exception {
        order.addItem(item(1L, 1, 10.0));
        order.setStatus(Status.PLACED);
        assertThrows(CannotAddItemsToPlacedOrderException.class, () -> order.addItem(item(2L, 0, -1.0)));
        assertEquals(1, order.getItems().size());
        assertEquals(Status.PLACED, order.getStatus());
    }

    @Test
    void removeItemRemovesTheOnlyItemAndClearsTheStatus() throws Exception {
        Item existing = item(1L, 2, 10.0);
        order.addItem(existing);
        order.removeItem(existing);
        assertTrue(order.getItems().isEmpty());
        assertNull(order.getStatus());
    }

    @Test
    void removeItemMatchesByProductIdRegardlessOfQuantityAndPrice() throws Exception {
        Item existing = item(1000L, 5, 10.0);
        Item request = item(1000L, 1, 99.0);
        assertNotSame(existing.getProduct(), request.getProduct());
        order.addItem(existing);
        order.removeItem(request);
        assertTrue(order.getItems().isEmpty());
        assertNull(order.getStatus());
    }

    @Test
    void removeItemRemovesTheWholeMergedItemRatherThanSubtractingQuantity() throws Exception {
        order.addItem(item(1L, 2, 10.0));
        order.addItem(item(1L, 3, 20.0));
        order.removeItem(item(1L, 1, 10.0));
        assertTrue(order.getItems().isEmpty());
        assertNull(order.getStatus());
    }

    @Test
    void removeItemFindsTheTargetAnywhereInTheListAndPreservesOtherItems() throws Exception {
        Item first = item(1L, 2, 10.0);
        Item second = item(2L, 3, 20.0);
        Item third = item(3L, 4, 30.0);
        order.addItem(first);
        order.addItem(second);
        order.addItem(third);
        order.removeItem(item(2L, 1, 0.0));
        assertEquals(Arrays.asList(first, third), order.getItems());
        assertEquals(2, first.getQuantity());
        assertEquals(10.0, first.getPrice());
        assertEquals(4, third.getQuantity());
        assertEquals(30.0, third.getPrice());
        assertEquals(Status.UNCONFIRMED, order.getStatus());
        order.removeItem(third);
        assertEquals(Arrays.asList(first), order.getItems());
        assertEquals(Status.UNCONFIRMED, order.getStatus());
        order.removeItem(first);
        assertTrue(order.getItems().isEmpty());
        assertNull(order.getStatus());
    }

    @Test
    void removeItemRejectsMissingProductsInAnEmptyOrder() {
        assertThrows(NonExistingItemException.class, () -> order.removeItem(item(1L, 1, 10.0)));
        assertTrue(order.getItems().isEmpty());
        assertNull(order.getStatus());
    }

    @Test
    void removeItemRejectsMissingProductsWithoutChangingExistingItemsOrStatus() throws Exception {
        Item first = item(1L, 2, 10.0);
        Item second = item(2L, 3, 20.0);
        order.addItem(first);
        order.addItem(second);
        assertThrows(NonExistingItemException.class, () -> order.removeItem(item(3L, 1, 10.0)));
        assertEquals(Arrays.asList(first, second), order.getItems());
        assertEquals(2, first.getQuantity());
        assertEquals(10.0, first.getPrice());
        assertEquals(3, second.getQuantity());
        assertEquals(20.0, second.getPrice());
        assertEquals(Status.UNCONFIRMED, order.getStatus());
    }

    @Test
    void removeItemComparesTheEntireLongProductId() throws Exception {
        Item existing = item(1L, 1, 10.0);
        order.addItem(existing);
        assertThrows(NonExistingItemException.class,
                () -> order.removeItem(item(1L + (1L << 32), 1, 10.0)));
        assertEquals(Arrays.asList(existing), order.getItems());
        assertEquals(Status.UNCONFIRMED, order.getStatus());
    }

    @Test
    void removeItemRejectsAProductThatWasAlreadyRemoved() throws Exception {
        Item existing = item(1L, 1, 10.0);
        order.addItem(existing);
        order.removeItem(existing);
        assertThrows(NonExistingItemException.class, () -> order.removeItem(existing));
        assertTrue(order.getItems().isEmpty());
        assertNull(order.getStatus());
    }

    @Test
    void removeItemIsAllowedOnPlacedOrdersAndKeepsStatusWhileItemsRemain() throws Exception {
        Item first = item(1L, 1, 10.0);
        Item second = item(2L, 1, 20.0);
        order.addItem(first);
        order.addItem(second);
        order.setStatus(Status.PLACED);
        order.removeItem(first);
        assertEquals(Arrays.asList(second), order.getItems());
        assertEquals(Status.PLACED, order.getStatus());
        order.removeItem(second);
        assertTrue(order.getItems().isEmpty());
        assertNull(order.getStatus());
    }

    @Test
    void removeItemKeepsPlacedStatusWhenTheProductDoesNotExist() throws Exception {
        Item existing = item(1L, 1, 10.0);
        order.addItem(existing);
        order.setStatus(Status.PLACED);
        assertThrows(NonExistingItemException.class, () -> order.removeItem(item(2L, 1, 10.0)));
        assertEquals(Arrays.asList(existing), order.getItems());
        assertEquals(Status.PLACED, order.getStatus());
    }

    @Test
    void addItemCanStartAnUnconfirmedOrderAgainAfterAllItemsAreRemoved() throws Exception {
        Item first = item(1L, 1, 10.0);
        order.addItem(first);
        order.setStatus(Status.PLACED);
        order.removeItem(first);
        Item next = item(2L, 2, 20.0);
        order.addItem(next);
        assertEquals(Arrays.asList(next), order.getItems());
        assertEquals(Status.UNCONFIRMED, order.getStatus());
    }

    private static Item item(long productId, int quantity, double price) {
        Product product = mock(Product.class);
        when(product.getId()).thenReturn(productId);
        return new TestItem(product, quantity, price);
    }

    // A mutable test double lets assertions observe the actual effects of Order's setters.
    private static class TestItem implements Item {
        private final Product product;
        private int quantity;
        private double price;

        TestItem(Product product, int quantity, double price) {
            this.product = product;
            this.quantity = quantity;
            this.price = price;
        }

        @Override
        public Product getProduct() {
            return product;
        }

        @Override
        public int getQuantity() {
            return quantity;
        }

        @Override
        public void setQuantity(int quantity) {
            this.quantity = quantity;
        }

        @Override
        public double getPrice() {
            return price;
        }

        @Override
        public void setPrice(double price) {
            this.price = price;
        }
    }

}
