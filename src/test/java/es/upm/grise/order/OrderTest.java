package es.upm.grise.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.upm.grise.order.exceptions.CannotAddItemsToPlacedOrderException;
import es.upm.grise.order.exceptions.IncorrectItemException;
import es.upm.grise.order.exceptions.NonExistingItemException;

class OrderTest {

	private static final double DELTA = 1e-9;

	private Order order;

	@BeforeEach
	public void setUp() {
		order = new Order();
	}

	/*
	 * Helpers
	 */

	// Product is an interface: a Mockito mock that only answers its id.
	// A new mock is created each time, so two products with the same id
	// are different objects (the same product sold by several providers).
	private static Product product(long id) {
		Product product = mock(Product.class);
		when(product.getId()).thenReturn(id);
		return product;
	}

	// Item is an interface with setters, so a small stateful test double is
	// used to check the final quantity and price of the items in the order.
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

	private static Item item(long productId, int quantity, double price) {
		return new TestItem(product(productId), quantity, price);
	}

	/*
	 * Constructor
	 */

	@Test
	public void newOrderHasEmptyItemList() {
		assertNotNull(order.getItems());
		assertTrue(order.getItems().isEmpty());
	}

	@Test
	public void newOrderHasNullStatus() {
		assertNull(order.getStatus());
	}

	/*
	 * addItem
	 */

	@Test
	public void addItemAddsItemToList() throws Exception {
		Item item = item(1, 2, 10.0);

		order.addItem(item);

		assertEquals(1, order.getItems().size());
		assertSame(item, order.getItems().get(0));
	}

	@Test
	public void addFirstItemSetsStatusUnconfirmed() throws Exception {
		order.addItem(item(1, 1, 10.0));

		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	public void addItemsOfDifferentProductsKeepsAllOfThem() throws Exception {
		Item first = item(1, 1, 10.0);
		Item second = item(2, 3, 5.0);

		order.addItem(first);
		order.addItem(second);

		assertEquals(2, order.getItems().size());
		assertSame(first, order.getItems().get(0));
		assertSame(second, order.getItems().get(1));
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	public void addItemToPlacedOrderThrowsCannotAddItemsToPlacedOrderException() {
		order.setStatus(Status.PLACED);

		assertThrows(CannotAddItemsToPlacedOrderException.class, () -> order.addItem(item(1, 1, 10.0)));
		assertTrue(order.getItems().isEmpty());
		assertEquals(Status.PLACED, order.getStatus());
	}

	@Test
	public void addItemToPlacedOrderWithItemsDoesNotChangeIt() throws Exception {
		Item existing = item(1, 2, 10.0);
		order.addItem(existing);
		order.setStatus(Status.PLACED);

		assertThrows(CannotAddItemsToPlacedOrderException.class, () -> order.addItem(item(1, 3, 10.0)));
		assertEquals(1, order.getItems().size());
		assertEquals(2, existing.getQuantity());
		assertEquals(Status.PLACED, order.getStatus());
	}

	@Test
	public void addItemWithNegativePriceThrowsIncorrectItemException() {
		assertThrows(IncorrectItemException.class, () -> order.addItem(item(1, 1, -0.01)));
		assertTrue(order.getItems().isEmpty());
		assertNull(order.getStatus());
	}

	@Test
	public void addItemWithZeroPriceIsAccepted() throws Exception {
		Item free = item(1, 1, 0.0);

		order.addItem(free);

		assertEquals(1, order.getItems().size());
		assertSame(free, order.getItems().get(0));
	}

	@Test
	public void addItemWithZeroQuantityThrowsIncorrectItemException() {
		assertThrows(IncorrectItemException.class, () -> order.addItem(item(1, 0, 10.0)));
		assertTrue(order.getItems().isEmpty());
		assertNull(order.getStatus());
	}

	@Test
	public void addItemWithNegativeQuantityThrowsIncorrectItemException() {
		assertThrows(IncorrectItemException.class, () -> order.addItem(item(1, -1, 10.0)));
		assertTrue(order.getItems().isEmpty());
		assertNull(order.getStatus());
	}

	@Test
	public void addIncorrectItemOfExistingProductDoesNotChangeExistingItem() throws Exception {
		Item existing = item(1, 2, 10.0);
		order.addItem(existing);

		assertThrows(IncorrectItemException.class, () -> order.addItem(item(1, 0, 20.0)));
		assertThrows(IncorrectItemException.class, () -> order.addItem(item(1, 3, -20.0)));
		assertEquals(1, order.getItems().size());
		assertEquals(2, existing.getQuantity());
		assertEquals(10.0, existing.getPrice(), DELTA);
	}

	@Test
	public void addExistingItemWithSamePriceIncrementsQuantity() throws Exception {
		Item existing = item(1, 2, 10.0);
		order.addItem(existing);

		order.addItem(item(1, 3, 10.0));

		assertEquals(1, order.getItems().size());
		assertSame(existing, order.getItems().get(0));
		assertEquals(5, existing.getQuantity());
		assertEquals(10.0, existing.getPrice(), DELTA);
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	public void addExistingItemWithHigherPriceIncrementsQuantityAndKeepsHigherPrice() throws Exception {
		Item existing = item(1, 2, 10.0);
		order.addItem(existing);

		order.addItem(item(1, 3, 12.5));

		assertEquals(1, order.getItems().size());
		assertSame(existing, order.getItems().get(0));
		assertEquals(5, existing.getQuantity());
		assertEquals(12.5, existing.getPrice(), DELTA);
	}

	@Test
	public void addExistingItemWithLowerPriceIncrementsQuantityAndKeepsHigherPrice() throws Exception {
		Item existing = item(1, 2, 10.0);
		order.addItem(existing);

		order.addItem(item(1, 3, 7.5));

		assertEquals(1, order.getItems().size());
		assertSame(existing, order.getItems().get(0));
		assertEquals(5, existing.getQuantity());
		assertEquals(10.0, existing.getPrice(), DELTA);
	}

	@Test
	public void addExistingItemOnlyMergesWithItemOfSameProduct() throws Exception {
		Item first = item(1, 1, 10.0);
		Item second = item(2, 1, 20.0);
		order.addItem(first);
		order.addItem(second);

		order.addItem(item(2, 4, 25.0));

		assertEquals(2, order.getItems().size());
		assertEquals(1, first.getQuantity());
		assertEquals(10.0, first.getPrice(), DELTA);
		assertEquals(5, second.getQuantity());
		assertEquals(25.0, second.getPrice(), DELTA);
	}

	/*
	 * removeItem
	 */

	@Test
	public void removeItemRemovesItFromList() throws Exception {
		Item first = item(1, 1, 10.0);
		Item second = item(2, 1, 20.0);
		order.addItem(first);
		order.addItem(second);

		order.removeItem(first);

		assertEquals(1, order.getItems().size());
		assertSame(second, order.getItems().get(0));
	}

	@Test
	public void removeItemOfSameProductRemovesExistingItem() throws Exception {
		order.addItem(item(1, 2, 10.0));

		order.removeItem(item(1, 2, 10.0));

		assertTrue(order.getItems().isEmpty());
	}

	@Test
	public void removeItemFromEmptyOrderThrowsNonExistingItemException() {
		assertThrows(NonExistingItemException.class, () -> order.removeItem(item(1, 1, 10.0)));
		assertTrue(order.getItems().isEmpty());
		assertNull(order.getStatus());
	}

	@Test
	public void removeNonExistingItemThrowsNonExistingItemExceptionAndKeepsOrder() throws Exception {
		Item existing = item(1, 1, 10.0);
		order.addItem(existing);

		assertThrows(NonExistingItemException.class, () -> order.removeItem(item(2, 1, 10.0)));
		assertEquals(1, order.getItems().size());
		assertSame(existing, order.getItems().get(0));
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	public void removeSameItemTwiceThrowsNonExistingItemException() throws Exception {
		Item item = item(1, 1, 10.0);
		order.addItem(item);
		order.removeItem(item);

		assertThrows(NonExistingItemException.class, () -> order.removeItem(item));
	}

	@Test
	public void removeLastItemSetsStatusNull() throws Exception {
		Item item = item(1, 1, 10.0);
		order.addItem(item);

		order.removeItem(item);

		assertTrue(order.getItems().isEmpty());
		assertNull(order.getStatus());
	}

	@Test
	public void removeItemThatDoesNotEmptyOrderKeepsStatusUnconfirmed() throws Exception {
		Item first = item(1, 1, 10.0);
		order.addItem(first);
		order.addItem(item(2, 1, 20.0));

		order.removeItem(first);

		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	public void addItemAfterEmptyingOrderSetsStatusUnconfirmedAgain() throws Exception {
		Item first = item(1, 1, 10.0);
		order.addItem(first);
		order.removeItem(first);

		order.addItem(item(2, 1, 20.0));

		assertEquals(1, order.getItems().size());
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

}
