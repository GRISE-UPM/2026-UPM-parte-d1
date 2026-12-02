package es.upm.grise.order;

import org.junit.jupiter.api.Test;

import es.upm.grise.order.exceptions.CannotAddItemsToPlacedOrderException;
import es.upm.grise.order.exceptions.IncorrectItemException;
import es.upm.grise.order.exceptions.NonExistingItemException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderTest {

	@Test
	public void newOrderIsEmptyAndHasNullStatus() {
		Order order = new Order();

		assertTrue(order.getItems().isEmpty());
		assertEquals(null, order.getStatus());
	}

	@Test
	public void firstItemMakesOrderUnconfirmed() throws Exception {
		Order order = new Order();
		Item item = item(1L, 2, 10.0);

		order.addItem(item);

		assertEquals(Status.UNCONFIRMED, order.getStatus());
		assertEquals(1, order.getItems().size());
		assertSame(item, order.getItems().get(0));
	}

	@Test
	public void negativePriceIsRejected() {
		Order order = new Order();

		assertThrows(IncorrectItemException.class,
			() -> order.addItem(item(1L, 1, -0.01)));
		assertTrue(order.getItems().isEmpty());
		assertEquals(null, order.getStatus());
	}

	@Test
	public void zeroPriceIsAccepted() throws Exception {
		Order order = new Order();

		order.addItem(item(1L, 1, 0.0));

		assertEquals(1, order.getItems().size());
	}

	@Test
	public void nonPositiveQuantityIsRejected() {
		Order order = new Order();

		assertThrows(IncorrectItemException.class,
			() -> order.addItem(item(1L, 0, 10.0)));
		assertThrows(IncorrectItemException.class,
			() -> order.addItem(item(1L, -1, 10.0)));
		assertTrue(order.getItems().isEmpty());
	}

	@Test
	public void placedOrderCannotAcceptItems() throws Exception {
		Order order = new Order();
		order.setStatus(Status.PLACED);

		assertThrows(CannotAddItemsToPlacedOrderException.class,
			() -> order.addItem(item(1L, 1, 10.0)));
		assertTrue(order.getItems().isEmpty());
	}

	@Test
	public void existingProductWithSamePriceIsMerged() throws Exception {
		Order order = new Order();
		Item first = item(1L, 2, 10.0);
		Item second = item(1L, 3, 10.0);

		order.addItem(first);
		order.addItem(second);

		assertEquals(1, order.getItems().size());
		assertEquals(5, first.getQuantity());
		assertEquals(10.0, first.getPrice());
	}

	@Test
	public void existingProductWithHigherNewPriceUsesHigherPrice() throws Exception {
		Order order = new Order();
		Item first = item(1L, 2, 10.0);
		Item second = item(1L, 3, 15.0);

		order.addItem(first);
		order.addItem(second);

		assertEquals(1, order.getItems().size());
		assertEquals(5, first.getQuantity());
		assertEquals(15.0, first.getPrice());
	}

	@Test
	public void existingProductWithLowerNewPriceKeepsHigherPrice() throws Exception {
		Order order = new Order();
		Item first = item(1L, 2, 15.0);
		Item second = item(1L, 3, 10.0);

		order.addItem(first);
		order.addItem(second);

		assertEquals(1, order.getItems().size());
		assertEquals(5, first.getQuantity());
		assertEquals(15.0, first.getPrice());
	}

	@Test
	public void differentProductsAreAddedSeparately() throws Exception {
		Order order = new Order();

		order.addItem(item(1L, 1, 10.0));
		order.addItem(item(2L, 1, 10.0));

		assertEquals(2, order.getItems().size());
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	public void removeExistingItem() throws Exception {
		Order order = new Order();
		Item first = item(1L, 1, 10.0);
		Item second = item(2L, 1, 20.0);
		order.addItem(first);
		order.addItem(second);

		order.removeItem(first);

		assertEquals(1, order.getItems().size());
		assertSame(second, order.getItems().get(0));
		assertEquals(Status.UNCONFIRMED, order.getStatus());
	}

	@Test
	public void removingLastItemResetsStatusToNull() throws Exception {
		Order order = new Order();
		Item item = item(1L, 1, 10.0);
		order.addItem(item);

		order.removeItem(item);

		assertTrue(order.getItems().isEmpty());
		assertEquals(null, order.getStatus());
	}

	@Test
	public void removingNonExistingItemIsRejected() throws Exception {
		Order order = new Order();
		order.addItem(item(1L, 1, 10.0));

		assertThrows(NonExistingItemException.class,
			() -> order.removeItem(item(2L, 1, 10.0)));
		assertEquals(1, order.getItems().size());
	}

	@Test
	public void statusCanBeSetAndRead() {
		Order order = new Order();

		order.setStatus(Status.PLACED);

		assertEquals(Status.PLACED, order.getStatus());
	}

	private Item item(long productId, int quantity, double price) {
		return new TestItem(productId, quantity, price);
	}

	private static class TestItem implements Item {
		private final Product product;
		private int quantity;
		private double price;

		TestItem(long productId, int quantity, double price) {
			this.product = () -> productId;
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
