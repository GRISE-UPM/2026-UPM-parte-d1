package es.upm.grise.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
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

	/**
	 * Crea un Item simulado (Mockito) con su Product y con estado:
	 * setQuantity/setPrice modifican lo que devuelven getQuantity/getPrice.
	 */
	private static Item item(long productId, int quantity, double price) {
		Product product = mock(Product.class);
		when(product.getId()).thenReturn(productId);

		int[] q = { quantity };
		double[] p = { price };

		Item item = mock(Item.class);
		when(item.getProduct()).thenReturn(product);
		when(item.getQuantity()).thenAnswer(inv -> q[0]);
		when(item.getPrice()).thenAnswer(inv -> p[0]);
		doAnswer(inv -> {
			q[0] = inv.getArgument(0);
			return null;
		}).when(item).setQuantity(anyInt());
		doAnswer(inv -> {
			p[0] = inv.getArgument(0);
			return null;
		}).when(item).setPrice(anyDouble());
		return item;
	}

	// ---------- Constructor ----------

	@Test
	void constructor_itemsIsEmptyAndNotNull() {
		assertNotNull(order.getItems());
		assertTrue(order.getItems().isEmpty());
	}

	@Test
	void constructor_statusIsNull() {
		assertNull(order.getStatus());
	}

	// ---------- addItem: caso básico ----------

	@Test
	void addItem_firstItem_isAddedAndStatusBecomesUnconfirmed() throws Exception {
		Item a = item(1, 2, 10.0);

		order.addItem(a);

		assertEquals(1, order.getItems().size());
		assertSame(a, order.getItems().get(0));
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	void addItem_differentProducts_areBothAdded() throws Exception {
		Item a = item(1, 1, 10.0);
		Item b = item(2, 3, 5.0);

		order.addItem(a);
		order.addItem(b);

		assertEquals(2, order.getItems().size());
		assertSame(a, order.getItems().get(0));
		assertSame(b, order.getItems().get(1));
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	// ---------- addItem: validaciones ----------

	@Test
	void addItem_priceZero_isAccepted() throws Exception {
		order.addItem(item(1, 1, 0.0));

		assertEquals(1, order.getItems().size());
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	void addItem_negativePrice_throwsIncorrectItem() {
		assertThrows(IncorrectItemException.class, () -> order.addItem(item(1, 1, -0.01)));
		assertTrue(order.getItems().isEmpty());
		assertNull(order.getStatus());
	}

	@Test
	void addItem_quantityZero_throwsIncorrectItem() {
		assertThrows(IncorrectItemException.class, () -> order.addItem(item(1, 0, 10.0)));
		assertTrue(order.getItems().isEmpty());
		assertNull(order.getStatus());
	}

	@Test
	void addItem_negativeQuantity_throwsIncorrectItem() {
		assertThrows(IncorrectItemException.class, () -> order.addItem(item(1, -3, 10.0)));
		assertTrue(order.getItems().isEmpty());
	}

	@Test
	void addItem_quantityOne_isAccepted() throws Exception {
		order.addItem(item(1, 1, 10.0));

		assertEquals(1, order.getItems().size());
	}

	// ---------- addItem: pedido PLACED ----------

	@Test
	void addItem_onPlacedOrder_throwsCannotAddItems() {
		order.setStatus(Status.PLACED);

		assertThrows(CannotAddItemsToPlacedOrderException.class, () -> order.addItem(item(1, 1, 10.0)));
		assertTrue(order.getItems().isEmpty());
		assertEquals(Status.PLACED, order.getStatus());
	}

	@Test
	void addItem_invalidItemOnPlacedOrder_throwsCannotAddItemsFirst() {
		// la especificación lista primero la comprobación de PLACED
		order.setStatus(Status.PLACED);

		assertThrows(CannotAddItemsToPlacedOrderException.class, () -> order.addItem(item(1, 0, -5.0)));
	}

	// ---------- addItem: item ya existente ----------

	@Test
	void addItem_sameProductSamePrice_incrementsQuantityAndDoesNotAdd() throws Exception {
		Item existing = item(1, 2, 10.0);
		Item repeated = item(1, 3, 10.0);
		order.addItem(existing);

		order.addItem(repeated);

		assertEquals(1, order.getItems().size());
		assertSame(existing, order.getItems().get(0));
		assertEquals(5, existing.getQuantity());
		assertEquals(10.0, existing.getPrice());
	}

	@Test
	void addItem_sameProductHigherNewPrice_incrementsQuantityAndKeepsHighestPrice() throws Exception {
		Item existing = item(1, 2, 10.0);
		Item repeated = item(1, 3, 15.0);
		order.addItem(existing);

		order.addItem(repeated);

		assertEquals(1, order.getItems().size());
		assertSame(existing, order.getItems().get(0));
		assertEquals(5, existing.getQuantity());
		assertEquals(15.0, existing.getPrice());
	}

	@Test
	void addItem_sameProductLowerNewPrice_incrementsQuantityAndKeepsHighestPrice() throws Exception {
		Item existing = item(1, 2, 10.0);
		Item repeated = item(1, 3, 4.0);
		order.addItem(existing);

		order.addItem(repeated);

		assertEquals(1, order.getItems().size());
		assertEquals(5, existing.getQuantity());
		assertEquals(10.0, existing.getPrice());
	}

	@Test
	void addItem_repeatedProductAmongSeveral_onlyMergesWithMatchingOne() throws Exception {
		Item a = item(1, 1, 10.0);
		Item b = item(2, 1, 20.0);
		order.addItem(a);
		order.addItem(b);

		order.addItem(item(2, 4, 20.0));

		assertEquals(2, order.getItems().size());
		assertEquals(1, a.getQuantity());
		assertEquals(5, b.getQuantity());
	}

	@Test
	void addItem_repeatedItemWithInvalidQuantity_throwsAndDoesNotModifyExisting() throws Exception {
		Item existing = item(1, 2, 10.0);
		order.addItem(existing);

		assertThrows(IncorrectItemException.class, () -> order.addItem(item(1, 0, 10.0)));

		assertEquals(2, existing.getQuantity());
		assertEquals(1, order.getItems().size());
	}

	// ---------- removeItem ----------

	@Test
	void removeItem_existingItem_isRemovedAndStatusStaysUnconfirmedIfNotEmpty() throws Exception {
		Item a = item(1, 1, 10.0);
		Item b = item(2, 1, 20.0);
		order.addItem(a);
		order.addItem(b);

		order.removeItem(a);

		assertEquals(1, order.getItems().size());
		assertSame(b, order.getItems().get(0));
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	void removeItem_lastItem_leavesEmptyListAndNullStatus() throws Exception {
		Item a = item(1, 1, 10.0);
		order.addItem(a);

		order.removeItem(a);

		assertTrue(order.getItems().isEmpty());
		assertNull(order.getStatus());
	}

	@Test
	void removeItem_nonExistingItem_throwsNonExistingItem() throws Exception {
		order.addItem(item(1, 1, 10.0));

		assertThrows(NonExistingItemException.class, () -> order.removeItem(item(2, 1, 10.0)));

		assertEquals(1, order.getItems().size());
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	void removeItem_onEmptyOrder_throwsNonExistingItem() {
		assertThrows(NonExistingItemException.class, () -> order.removeItem(item(1, 1, 10.0)));
		assertNull(order.getStatus());
	}

	@Test
	void removeItem_otherInstanceOfSameProduct_removesTheExistingItem() throws Exception {
		order.addItem(item(1, 2, 10.0));

		order.removeItem(item(1, 5, 99.0));

		assertTrue(order.getItems().isEmpty());
		assertNull(order.getStatus());
	}

	@Test
	void removeItem_thenAddAgain_statusReturnsToUnconfirmed() throws Exception {
		Item a = item(1, 1, 10.0);
		order.addItem(a);
		order.removeItem(a);

		order.addItem(item(3, 1, 7.0));

		assertEquals(1, order.getItems().size());
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	// ---------- status ----------

	@Test
	void setStatus_changesStatus() {
		order.setStatus(Status.PLACED);
		assertEquals(Status.PLACED, order.getStatus());

		order.setStatus(null);
		assertNull(order.getStatus());
	}
}
