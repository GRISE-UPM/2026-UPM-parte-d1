package es.upm.grise.order;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.upm.grise.order.exceptions.CannotAddItemsToPlacedOrderException;
import es.upm.grise.order.exceptions.IncorrectItemException;
import es.upm.grise.order.exceptions.NonExistingItemException;

/**
 * Pruebas de unidad de la clase Order según ESP-OrderSpecification.pdf.
 *
 * Item y Product son interfaces, por lo que se sustituyen por mocks de Mockito
 * para probar Order de forma aislada.
 */
class OrderTest {

	private Order order;

	@BeforeEach
	void setUp() {
		order = new Order();
	}

	/*
	 * Utilidades para crear mocks
	 */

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

	/*
	 * Inicialización
	 */

	@Nested
	@DisplayName("Inicialización")
	class Initialization {

		@Test
		@DisplayName("La lista de items está vacía al crear la order")
		void itemsListIsEmptyOnCreation() {
			assertNotNull(order.getItems());
			assertTrue(order.getItems().isEmpty());
		}

		@Test
		@DisplayName("El status es null al crear la order")
		void statusIsNullOnCreation() {
			assertNull(order.getStatus());
		}
	}

	/*
	 * addItem
	 */

	@Nested
	@DisplayName("addItem")
	class AddItem {

		@Test
		@DisplayName("Añade el item a la lista de items")
		void addsItemToList() throws Exception {
			Item item = mockItem(1L, 10.0, 2);

			order.addItem(item);

			assertEquals(1, order.getItems().size());
			assertSame(item, order.getItems().get(0));
		}

		@Test
		@DisplayName("Al añadir el primer item el status pasa a UNCONFIRMED")
		void firstItemSetsStatusUnconfirmed() throws Exception {
			order.addItem(mockItem(1L, 10.0, 1));

			assertEquals(Status.UNCONFIRMED, order.getStatus());
		}

		@Test
		@DisplayName("Añadir items de productos distintos los guarda todos y mantiene UNCONFIRMED")
		void addsItemsOfDifferentProducts() throws Exception {
			Item item1 = mockItem(1L, 10.0, 1);
			Item item2 = mockItem(2L, 20.0, 3);

			order.addItem(item1);
			order.addItem(item2);

			assertEquals(2, order.getItems().size());
			assertTrue(order.getItems().contains(item1));
			assertTrue(order.getItems().contains(item2));
			assertEquals(Status.UNCONFIRMED, order.getStatus());
		}

		@Test
		@DisplayName("Si el status es PLACED lanza CannotAddItemsToPlacedOrderException")
		void placedOrderThrowsException() throws Exception {
			order.addItem(mockItem(1L, 10.0, 1));
			order.setStatus(Status.PLACED);
			Item newItem = mockItem(2L, 5.0, 1);

			assertThrows(CannotAddItemsToPlacedOrderException.class, () -> order.addItem(newItem));
			assertEquals(1, order.getItems().size());
			assertEquals(Status.PLACED, order.getStatus());
		}

		@Test
		@DisplayName("Si el status es PLACED lanza la excepción aunque el item sea incorrecto")
		void placedOrderCheckedBeforeItemValidation() {
			order.setStatus(Status.PLACED);
			Item invalidItem = mockItem(1L, -1.0, 0);

			assertThrows(CannotAddItemsToPlacedOrderException.class, () -> order.addItem(invalidItem));
		}

		@Test
		@DisplayName("Un price negativo lanza IncorrectItemException")
		void negativePriceThrowsException() {
			Item item = mockItem(1L, -0.01, 1);

			assertThrows(IncorrectItemException.class, () -> order.addItem(item));
			assertTrue(order.getItems().isEmpty());
			assertNull(order.getStatus());
		}

		@Test
		@DisplayName("Un price igual a cero es válido (valor límite)")
		void zeroPriceIsValid() {
			Item item = mockItem(1L, 0.0, 1);

			assertDoesNotThrow(() -> order.addItem(item));
			assertEquals(1, order.getItems().size());
		}

		@Test
		@DisplayName("Una quantity igual a cero lanza IncorrectItemException")
		void zeroQuantityThrowsException() {
			Item item = mockItem(1L, 10.0, 0);

			assertThrows(IncorrectItemException.class, () -> order.addItem(item));
			assertTrue(order.getItems().isEmpty());
			assertNull(order.getStatus());
		}

		@Test
		@DisplayName("Una quantity negativa lanza IncorrectItemException")
		void negativeQuantityThrowsException() {
			Item item = mockItem(1L, 10.0, -5);

			assertThrows(IncorrectItemException.class, () -> order.addItem(item));
			assertTrue(order.getItems().isEmpty());
		}

		@Test
		@DisplayName("Una quantity igual a uno es válida (valor límite)")
		void quantityOneIsValid() {
			Item item = mockItem(1L, 10.0, 1);

			assertDoesNotThrow(() -> order.addItem(item));
			assertEquals(1, order.getItems().size());
		}

		@Test
		@DisplayName("Un item incorrecto no altera una order que ya tenía items")
		void incorrectItemDoesNotModifyExistingOrder() throws Exception {
			Item existing = mockItem(1L, 10.0, 2);
			order.addItem(existing);
			Item invalid = mockItem(1L, 10.0, 0);

			assertThrows(IncorrectItemException.class, () -> order.addItem(invalid));
			assertEquals(1, order.getItems().size());
			verify(existing, never()).setQuantity(org.mockito.ArgumentMatchers.anyInt());
		}

		@Test
		@DisplayName("Mismo product y mismo price: no se añade e incrementa la quantity")
		void sameProductSamePriceIncrementsQuantity() throws Exception {
			Item existing = mockItem(1L, 10.0, 2);
			Item duplicate = mockItem(1L, 10.0, 3);

			order.addItem(existing);
			order.addItem(duplicate);

			assertEquals(1, order.getItems().size());
			assertSame(existing, order.getItems().get(0));
			verify(existing).setQuantity(5);
			verify(existing, never()).setPrice(anyDouble());
		}

		@Test
		@DisplayName("Mismo product con price mayor: incrementa quantity y se queda el price más alto")
		void sameProductHigherPriceKeepsHighestPrice() throws Exception {
			Item existing = mockItem(1L, 10.0, 2);
			Item duplicate = mockItem(1L, 15.0, 4);

			order.addItem(existing);
			order.addItem(duplicate);

			assertEquals(1, order.getItems().size());
			assertSame(existing, order.getItems().get(0));
			verify(existing).setQuantity(6);
			verify(existing).setPrice(15.0);
		}

		@Test
		@DisplayName("Mismo product con price menor: incrementa quantity y mantiene el price más alto")
		void sameProductLowerPriceKeepsHighestPrice() throws Exception {
			Item existing = mockItem(1L, 20.0, 1);
			Item duplicate = mockItem(1L, 5.0, 1);

			order.addItem(existing);
			order.addItem(duplicate);

			assertEquals(1, order.getItems().size());
			assertSame(existing, order.getItems().get(0));
			verify(existing).setQuantity(2);
			verify(existing, never()).setPrice(5.0);
		}

		@Test
		@DisplayName("El item existente se identifica por el id del product, no por la instancia")
		void existingItemIdentifiedByProductId() throws Exception {
			Item existing = mockItem(7L, 10.0, 1);
			Item sameIdOtherInstance = mockItem(7L, 10.0, 2);
			Item otherProduct = mockItem(8L, 10.0, 1);

			order.addItem(existing);
			order.addItem(otherProduct);
			order.addItem(sameIdOtherInstance);

			assertEquals(2, order.getItems().size());
			verify(existing).setQuantity(3);
			verify(otherProduct, never()).setQuantity(org.mockito.ArgumentMatchers.anyInt());
		}
	}

	/*
	 * removeItem
	 */

	@Nested
	@DisplayName("removeItem")
	class RemoveItem {

		@Test
		@DisplayName("Elimina el item de la lista de items")
		void removesItemFromList() throws Exception {
			Item item1 = mockItem(1L, 10.0, 1);
			Item item2 = mockItem(2L, 20.0, 1);
			order.addItem(item1);
			order.addItem(item2);

			order.removeItem(item1);

			assertEquals(1, order.getItems().size());
			assertSame(item2, order.getItems().get(0));
		}

		@Test
		@DisplayName("Si quedan items el status sigue siendo UNCONFIRMED")
		void statusRemainsUnconfirmedWhenItemsLeft() throws Exception {
			Item item1 = mockItem(1L, 10.0, 1);
			Item item2 = mockItem(2L, 20.0, 1);
			order.addItem(item1);
			order.addItem(item2);

			order.removeItem(item2);

			assertEquals(Status.UNCONFIRMED, order.getStatus());
		}

		@Test
		@DisplayName("Si la lista queda vacía el status pasa a null")
		void statusNullWhenListBecomesEmpty() throws Exception {
			Item item = mockItem(1L, 10.0, 1);
			order.addItem(item);

			order.removeItem(item);

			assertTrue(order.getItems().isEmpty());
			assertNull(order.getStatus());
		}

		@Test
		@DisplayName("Eliminar un item que no existe lanza NonExistingItemException")
		void removingNonExistingItemThrowsException() throws Exception {
			Item item = mockItem(1L, 10.0, 1);
			order.addItem(item);
			Item notInOrder = mockItem(99L, 10.0, 1);

			assertThrows(NonExistingItemException.class, () -> order.removeItem(notInOrder));
			assertEquals(1, order.getItems().size());
			assertEquals(Status.UNCONFIRMED, order.getStatus());
		}

		@Test
		@DisplayName("Eliminar de una order vacía lanza NonExistingItemException")
		void removingFromEmptyOrderThrowsException() {
			Item item = mockItem(1L, 10.0, 1);

			assertThrows(NonExistingItemException.class, () -> order.removeItem(item));
			assertNull(order.getStatus());
		}

		@Test
		@DisplayName("Se elimina el item cuyo product tiene el mismo id")
		void removesItemWithSameProductId() throws Exception {
			Item stored = mockItem(3L, 10.0, 1);
			order.addItem(stored);
			Item sameProduct = mockItem(3L, 99.0, 5);

			order.removeItem(sameProduct);

			assertTrue(order.getItems().isEmpty());
			assertNull(order.getStatus());
		}

		@Test
		@DisplayName("Tras vaciar la order se puede volver a añadir y el status vuelve a UNCONFIRMED")
		void addAfterEmptyingSetsUnconfirmedAgain() throws Exception {
			Item item = mockItem(1L, 10.0, 1);
			order.addItem(item);
			order.removeItem(item);

			order.addItem(mockItem(2L, 5.0, 1));

			assertEquals(1, order.getItems().size());
			assertEquals(Status.UNCONFIRMED, order.getStatus());
		}
	}
}