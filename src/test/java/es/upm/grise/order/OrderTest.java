package es.upm.grise.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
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

	private Product mockProduct(long id) {
		Product product = mock(Product.class);
		when(product.getId()).thenReturn(id);
		return product;
	}

	private Item mockItem(long productId, double price, int quantity) {
		Product product = mockProduct(productId);
		Item item = mock(Item.class);
		when(item.getProduct()).thenReturn(product);
		when(item.getPrice()).thenReturn(price);
		when(item.getQuantity()).thenReturn(quantity);
		return item;
	}

	// ---------- Constructor ----------

	@Test
	void tc01_constructorItemsListIsEmpty() {
		assertTrue(order.getItems().isEmpty());
	}

	@Test
	void tc02_constructorStatusIsNull() {
		assertNull(order.getStatus());
	}

	// ---------- addItem ----------

	@Test
	void tc03_addItemToPlacedOrderThrowsException() {
		order.setStatus(Status.PLACED);
		Item item = mockItem(1L, 10.0, 2);

		assertThrows(CannotAddItemsToPlacedOrderException.class, () -> order.addItem(item));
		assertTrue(order.getItems().isEmpty());
	}

	@Test
	void tc04_addItemWithNegativePriceThrowsException() {
		Item item = mockItem(1L, -0.01, 1);

		assertThrows(IncorrectItemException.class, () -> order.addItem(item));
		assertTrue(order.getItems().isEmpty());
		assertNull(order.getStatus());
	}

	@Test
	void tc05_addItemWithZeroPriceIsAccepted() throws Exception {
		Item item = mockItem(1L, 0.0, 1);

		order.addItem(item);

		assertEquals(1, order.getItems().size());
		assertSame(item, order.getItems().get(0));
	}

	@Test
	void tc06_addItemWithZeroQuantityThrowsException() {
		Item item = mockItem(1L, 10.0, 0);

		assertThrows(IncorrectItemException.class, () -> order.addItem(item));
		assertTrue(order.getItems().isEmpty());
		assertNull(order.getStatus());
	}

	@Test
	void tc07_addItemWithNegativeQuantityThrowsException() {
		Item item = mockItem(1L, 10.0, -1);

		assertThrows(IncorrectItemException.class, () -> order.addItem(item));
		assertTrue(order.getItems().isEmpty());
		assertNull(order.getStatus());
	}

	@Test
	void tc08_addItemWithQuantityOneIsAccepted() throws Exception {
		Item item = mockItem(1L, 10.0, 1);

		order.addItem(item);

		assertEquals(1, order.getItems().size());
		assertSame(item, order.getItems().get(0));
	}

	@Test
	void tc09_addFirstItemChangesStatusToUnconfirmed() throws Exception {
		Item item = mockItem(1L, 10.0, 2);

		order.addItem(item);

		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	void tc10_addSecondItemOfDifferentProductKeepsUnconfirmed() throws Exception {
		Item itemA = mockItem(1L, 10.0, 2);
		Item itemB = mockItem(2L, 10.0, 1);
		order.addItem(itemA);

		order.addItem(itemB);

		assertEquals(2, order.getItems().size());
		assertTrue(order.getItems().contains(itemA));
		assertTrue(order.getItems().contains(itemB));
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	void tc11_addItemSameProductSamePriceIncrementsQuantity() throws Exception {
		Item existingItem = mockItem(1L, 10.0, 2);
		Item newItem = mockItem(1L, 10.0, 3);
		order.addItem(existingItem);

		order.addItem(newItem);

		assertEquals(1, order.getItems().size());
		assertSame(existingItem, order.getItems().get(0));
		verify(existingItem).setQuantity(5);
		verify(existingItem, never()).setPrice(anyDouble());
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	void tc12_addItemSameProductHigherPriceUpdatesPriceAndQuantity() throws Exception {
		Item existingItem = mockItem(1L, 10.0, 2);
		Item newItem = mockItem(1L, 15.0, 3);
		order.addItem(existingItem);

		order.addItem(newItem);

		assertEquals(1, order.getItems().size());
		assertSame(existingItem, order.getItems().get(0));
		verify(existingItem).setQuantity(5);
		verify(existingItem).setPrice(15.0);
	}

	@Test
	void tc13_addItemSameProductLowerPriceKeepsHigherPrice() throws Exception {
		Item existingItem = mockItem(1L, 10.0, 2);
		Item newItem = mockItem(1L, 5.0, 3);
		order.addItem(existingItem);

		order.addItem(newItem);

		assertEquals(1, order.getItems().size());
		assertSame(existingItem, order.getItems().get(0));
		verify(existingItem).setQuantity(5);
		verify(existingItem, never()).setPrice(5.0);
	}

	@Test
	void tc14_addItemMergesWithMatchingItemNotFirstInList() throws Exception {
		Item itemA = mockItem(1L, 10.0, 2);
		Item itemB = mockItem(2L, 20.0, 1);
		Item itemC = mockItem(2L, 20.0, 4);
		order.addItem(itemA);
		order.addItem(itemB);

		order.addItem(itemC);

		assertEquals(2, order.getItems().size());
		verify(itemB).setQuantity(5);
		verify(itemA, never()).setQuantity(anyInt());
		verify(itemA, never()).setPrice(anyDouble());
	}

	@Test
	void tc15_addItemAfterEmptyingOrderChangesStatusToUnconfirmed() throws Exception {
		Item itemA = mockItem(1L, 10.0, 1);
		Item itemB = mockItem(2L, 10.0, 1);
		order.addItem(itemA);
		order.removeItem(itemA);

		order.addItem(itemB);

		assertEquals(1, order.getItems().size());
		assertSame(itemB, order.getItems().get(0));
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	// ---------- removeItem ----------

	@Test
	void tc16_removeItemFromEmptyOrderThrowsException() {
		Item item = mockItem(1L, 10.0, 1);

		assertThrows(NonExistingItemException.class, () -> order.removeItem(item));
		assertNull(order.getStatus());
	}

	@Test
	void tc17_removeNonExistingItemThrowsException() throws Exception {
		Item itemA = mockItem(1L, 10.0, 1);
		Item itemB = mockItem(2L, 10.0, 1);
		order.addItem(itemA);

		assertThrows(NonExistingItemException.class, () -> order.removeItem(itemB));
		assertEquals(1, order.getItems().size());
		assertSame(itemA, order.getItems().get(0));
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	void tc18_removeLastItemChangesStatusToNull() throws Exception {
		Item itemA = mockItem(1L, 10.0, 1);
		order.addItem(itemA);

		order.removeItem(itemA);

		assertTrue(order.getItems().isEmpty());
		assertNull(order.getStatus());
	}

	@Test
	void tc19_removeItemKeepsRemainingItems() throws Exception {
		Item itemA = mockItem(1L, 10.0, 1);
		Item itemB = mockItem(2L, 10.0, 1);
		order.addItem(itemA);
		order.addItem(itemB);

		order.removeItem(itemB);

		assertEquals(1, order.getItems().size());
		assertSame(itemA, order.getItems().get(0));
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}
}
