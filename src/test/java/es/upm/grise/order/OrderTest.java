package es.upm.grise.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

	private Item createMockItem(long productId, double price, int quantity) {
		Product product = mock(Product.class);
		when(product.getId()).thenReturn(productId);

		Item item = mock(Item.class);
		when(item.getProduct()).thenReturn(product);
		when(item.getPrice()).thenReturn(price);
		when(item.getQuantity()).thenReturn(quantity);

		return item;
	}

	// --- Inicialización ---

	@Test
	void testOrderInitialization() {
		assertNotNull(order.getItems());
		assertTrue(order.getItems().isEmpty());
		assertNull(order.getStatus());
	}

	// --- addItem: casos de error y validaciones ---

	@Test
	void testAddItemToPlacedOrderThrowsException() {
		order.setStatus(Status.PLACED);
		Item item = createMockItem(1L, 10.0, 1);

		assertThrows(CannotAddItemsToPlacedOrderException.class, () -> order.addItem(item));
	}

	@Test
	void testAddItemWithNegativePriceThrowsException() {
		Item item = createMockItem(1L, -0.01, 1);

		assertThrows(IncorrectItemException.class, () -> order.addItem(item));
	}

	@Test
	void testAddItemWithZeroQuantityThrowsException() {
		Item item = createMockItem(1L, 10.0, 0);

		assertThrows(IncorrectItemException.class, () -> order.addItem(item));
	}

	@Test
	void testAddItemWithNegativeQuantityThrowsException() {
		Item item = createMockItem(1L, 10.0, -3);

		assertThrows(IncorrectItemException.class, () -> order.addItem(item));
	}

	// --- addItem: casos válidos ---

	@Test
	void testAddFirstItemChangesStatusToUnconfirmed()
			throws CannotAddItemsToPlacedOrderException, IncorrectItemException {
		Item item = createMockItem(1L, 15.5, 2);

		order.addItem(item);

		assertEquals(1, order.getItems().size());
		assertTrue(order.getItems().contains(item));
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	void testAddItemWithZeroPriceIsAllowed()
			throws CannotAddItemsToPlacedOrderException, IncorrectItemException {
		Item item = createMockItem(1L, 0.0, 1);

		order.addItem(item);

		assertEquals(1, order.getItems().size());
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	void testAddMultipleDifferentItems()
			throws CannotAddItemsToPlacedOrderException, IncorrectItemException {
		Item item1 = createMockItem(1L, 10.0, 1);
		Item item2 = createMockItem(2L, 20.0, 3);

		order.addItem(item1);
		order.addItem(item2);

		assertEquals(2, order.getItems().size());
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	void testAddExistingItemWithSamePriceIncrementsQuantity()
			throws CannotAddItemsToPlacedOrderException, IncorrectItemException {
		Item existingItem = createMockItem(1L, 10.0, 2);
		Item newItem = createMockItem(1L, 10.0, 3);

		order.addItem(existingItem);
		order.addItem(newItem);

		assertEquals(1, order.getItems().size());
		verify(existingItem).setQuantity(5);
		verify(existingItem, never()).setPrice(10.0);
	}

	@Test
	void testAddExistingItemWithHigherPriceIncrementsQuantityAndUpdatesPrice()
			throws CannotAddItemsToPlacedOrderException, IncorrectItemException {
		Item existingItem = createMockItem(1L, 10.0, 2);
		Item newItem = createMockItem(1L, 15.0, 4);

		order.addItem(existingItem);
		order.addItem(newItem);

		assertEquals(1, order.getItems().size());
		verify(existingItem).setQuantity(6);
		verify(existingItem).setPrice(15.0);
	}

	@Test
	void testAddExistingItemWithLowerPriceIncrementsQuantityAndKeepsHigherPrice()
			throws CannotAddItemsToPlacedOrderException, IncorrectItemException {
		Item existingItem = createMockItem(1L, 20.0, 2);
		Item newItem = createMockItem(1L, 12.0, 3);

		order.addItem(existingItem);
		order.addItem(newItem);

		assertEquals(1, order.getItems().size());
		verify(existingItem).setQuantity(5);
		verify(existingItem).setPrice(20.0);
	}

	// --- removeItem ---

	@Test
	void testRemoveItemFromEmptyOrderThrowsException() {
		Item item = createMockItem(1L, 10.0, 1);

		assertThrows(NonExistingItemException.class, () -> order.removeItem(item));
	}

	@Test
	void testRemoveNonExistingItemThrowsException()
			throws CannotAddItemsToPlacedOrderException, IncorrectItemException {
		Item existingItem = createMockItem(1L, 10.0, 1);
		Item otherItem = createMockItem(2L, 10.0, 1);
		order.addItem(existingItem);

		assertThrows(NonExistingItemException.class, () -> order.removeItem(otherItem));
	}

	@Test
	void testRemoveOnlyItemEmptiesListAndResetsStatusToNull()
			throws CannotAddItemsToPlacedOrderException, IncorrectItemException, NonExistingItemException {
		Item item = createMockItem(1L, 10.0, 1);
		order.addItem(item);

		order.removeItem(item);

		assertTrue(order.getItems().isEmpty());
		assertNull(order.getStatus());
	}

	@Test
	void testRemoveOneOfMultipleItemsKeepsStatusUnconfirmed()
			throws CannotAddItemsToPlacedOrderException, IncorrectItemException, NonExistingItemException {
		Item item1 = createMockItem(1L, 10.0, 1);
		Item item2 = createMockItem(2L, 20.0, 2);
		order.addItem(item1);
		order.addItem(item2);

		order.removeItem(item1);

		assertEquals(1, order.getItems().size());
		assertTrue(order.getItems().contains(item2));
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}
}
