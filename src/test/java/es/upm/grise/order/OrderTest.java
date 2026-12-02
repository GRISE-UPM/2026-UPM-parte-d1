package es.upm.grise.order;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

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
 * Item y Product son interfaces sin implementación en el sistema, por lo que se
 * sustituyen por dobles de prueba de Mockito. Los mocks de Item guardan su
 * quantity y su price, de modo que las llamadas a setQuantity/setPrice que hace
 * Order se reflejan en getQuantity/getPrice, como haría un Item real.
 */
class OrderTest {

	private static final long PRODUCT_ID_A = 1L;
	private static final long PRODUCT_ID_B = 2L;

	private Order order;

	@BeforeEach
	void setUp() {
		order = new Order();
	}

	/*
	 * Utilidades para crear dobles de prueba
	 */

	private static Product mockProduct(long id) {
		Product product = mock(Product.class);
		when(product.getId()).thenReturn(id);
		return product;
	}

	private static Item mockItem(long productId, int quantity, double price) {
		return mockItem(mockProduct(productId), quantity, price);
	}

	private static Item mockItem(Product product, int quantity, double price) {
		Item item = mock(Item.class);
		AtomicInteger quantityState = new AtomicInteger(quantity);
		AtomicReference<Double> priceState = new AtomicReference<>(price);

		when(item.getProduct()).thenReturn(product);
		when(item.getQuantity()).thenAnswer(invocation -> quantityState.get());
		when(item.getPrice()).thenAnswer(invocation -> priceState.get());
		doAnswer(invocation -> {
			quantityState.set(invocation.getArgument(0));
			return null;
		}).when(item).setQuantity(anyInt());
		doAnswer(invocation -> {
			priceState.set(invocation.getArgument(0));
			return null;
		}).when(item).setPrice(anyDouble());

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
	 * getStatus / setStatus
	 */

	@Nested
	@DisplayName("getStatus / setStatus")
	class StatusAccessors {

		@Test
		@DisplayName("setStatus(PLACED) deja la order en PLACED")
		void setStatusPlaced() {
			order.setStatus(Status.PLACED);
			assertEquals(Status.PLACED, order.getStatus());
		}

		@Test
		@DisplayName("setStatus(UNCONFIRMED) deja la order en UNCONFIRMED")
		void setStatusUnconfirmed() {
			order.setStatus(Status.UNCONFIRMED);
			assertEquals(Status.UNCONFIRMED, order.getStatus());
		}
	}

	/*
	 * addItem
	 */

	@Nested
	@DisplayName("addItem")
	class AddItem {

		@Test
		@DisplayName("El item se añade a la lista de items")
		void itemIsAddedToList() throws Exception {
			Item item = mockItem(PRODUCT_ID_A, 1, 10.0);

			order.addItem(item);

			assertEquals(1, order.getItems().size());
			assertSame(item, order.getItems().get(0));
		}

		@Test
		@DisplayName("Items de productos distintos se añaden como elementos separados")
		void itemsOfDifferentProductsAreAddedSeparately() throws Exception {
			Item itemA = mockItem(PRODUCT_ID_A, 1, 10.0);
			Item itemB = mockItem(PRODUCT_ID_B, 2, 10.0);

			order.addItem(itemA);
			order.addItem(itemB);

			assertEquals(2, order.getItems().size());
			assertTrue(order.getItems().contains(itemA));
			assertTrue(order.getItems().contains(itemB));
		}

		@Test
		@DisplayName("Al añadir el primer item el status pasa a UNCONFIRMED")
		void firstItemSetsStatusUnconfirmed() throws Exception {
			order.addItem(mockItem(PRODUCT_ID_A, 1, 10.0));

			assertEquals(Status.UNCONFIRMED, order.getStatus());
		}

		@Test
		@DisplayName("Al añadir más items el status sigue siendo UNCONFIRMED")
		void furtherItemsKeepStatusUnconfirmed() throws Exception {
			order.addItem(mockItem(PRODUCT_ID_A, 1, 10.0));
			order.addItem(mockItem(PRODUCT_ID_B, 1, 10.0));

			assertEquals(Status.UNCONFIRMED, order.getStatus());
		}

		@Test
		@DisplayName("Añadir un item a una order PLACED lanza CannotAddItemsToPlacedOrderException")
		void addingToPlacedOrderThrows() {
			order.setStatus(Status.PLACED);
			Item item = mockItem(PRODUCT_ID_A, 1, 10.0);

			assertThrows(CannotAddItemsToPlacedOrderException.class, () -> order.addItem(item));
		}

		@Test
		@DisplayName("Una order PLACED no cambia al intentar añadir un item")
		void placedOrderIsUnchangedAfterFailedAdd() throws Exception {
			Item existing = mockItem(PRODUCT_ID_A, 1, 10.0);
			order.addItem(existing);
			order.setStatus(Status.PLACED);

			Item newItem = mockItem(PRODUCT_ID_B, 1, 10.0);
			Item sameProduct = mockItem(PRODUCT_ID_A, 3, 20.0);

			assertThrows(CannotAddItemsToPlacedOrderException.class, () -> order.addItem(newItem));
			assertThrows(CannotAddItemsToPlacedOrderException.class, () -> order.addItem(sameProduct));

			assertEquals(1, order.getItems().size());
			assertSame(existing, order.getItems().get(0));
			assertEquals(1, existing.getQuantity());
			assertEquals(10.0, existing.getPrice());
			assertEquals(Status.PLACED, order.getStatus());
		}

		@Test
		@DisplayName("Un price negativo lanza IncorrectItemException")
		void negativePriceThrows() {
			Item item = mockItem(PRODUCT_ID_A, 1, -0.01);

			assertThrows(IncorrectItemException.class, () -> order.addItem(item));
		}

		@Test
		@DisplayName("Un item con price negativo no se añade y el status sigue siendo null")
		void negativePriceItemIsNotAdded() {
			Item item = mockItem(PRODUCT_ID_A, 1, -5.0);

			assertThrows(IncorrectItemException.class, () -> order.addItem(item));

			assertTrue(order.getItems().isEmpty());
			assertNull(order.getStatus());
		}

		@Test
		@DisplayName("Un price igual a cero es válido (valor límite)")
		void zeroPriceIsAccepted() throws Exception {
			Item item = mockItem(PRODUCT_ID_A, 1, 0.0);

			assertDoesNotThrow(() -> order.addItem(item));

			assertEquals(1, order.getItems().size());
			assertSame(item, order.getItems().get(0));
		}

		@Test
		@DisplayName("Una quantity igual a cero lanza IncorrectItemException (valor límite)")
		void zeroQuantityThrows() {
			Item item = mockItem(PRODUCT_ID_A, 0, 10.0);

			assertThrows(IncorrectItemException.class, () -> order.addItem(item));
		}

		@Test
		@DisplayName("Una quantity negativa lanza IncorrectItemException")
		void negativeQuantityThrows() {
			Item item = mockItem(PRODUCT_ID_A, -1, 10.0);

			assertThrows(IncorrectItemException.class, () -> order.addItem(item));
		}

		@Test
		@DisplayName("Un item con quantity no válida no se añade y el status sigue siendo null")
		void invalidQuantityItemIsNotAdded() {
			Item item = mockItem(PRODUCT_ID_A, 0, 10.0);

			assertThrows(IncorrectItemException.class, () -> order.addItem(item));

			assertTrue(order.getItems().isEmpty());
			assertNull(order.getStatus());
		}

		@Test
		@DisplayName("Una quantity igual a uno es válida (valor límite)")
		void quantityOneIsAccepted() throws Exception {
			Item item = mockItem(PRODUCT_ID_A, 1, 10.0);

			assertDoesNotThrow(() -> order.addItem(item));

			assertEquals(1, order.getItems().size());
		}

		@Test
		@DisplayName("Un item no válido no modifica el item existente del mismo producto")
		void invalidItemDoesNotModifyExistingItem() throws Exception {
			Product product = mockProduct(PRODUCT_ID_A);
			Item existing = mockItem(product, 2, 10.0);
			order.addItem(existing);

			assertThrows(IncorrectItemException.class, () -> order.addItem(mockItem(product, 0, 10.0)));
			assertThrows(IncorrectItemException.class, () -> order.addItem(mockItem(product, 3, -1.0)));

			assertEquals(1, order.getItems().size());
			assertEquals(2, existing.getQuantity());
			assertEquals(10.0, existing.getPrice());
		}

		@Test
		@DisplayName("Mismo producto y mismo price: no se añade un nuevo item y se incrementa la quantity")
		void sameProductSamePriceIncrementsQuantity() throws Exception {
			Item existing = mockItem(PRODUCT_ID_A, 2, 10.0);
			Item duplicate = mockItem(PRODUCT_ID_A, 3, 10.0);

			order.addItem(existing);
			order.addItem(duplicate);

			assertEquals(1, order.getItems().size());
			assertSame(existing, order.getItems().get(0));
			assertEquals(5, existing.getQuantity());
			assertEquals(10.0, existing.getPrice());
			verify(existing).setQuantity(5);
		}

		@Test
		@DisplayName("Mismo producto (mismo id, distinta instancia de Product) se considera el mismo item")
		void sameProductIdDifferentInstanceIsSameItem() throws Exception {
			Item existing = mockItem(mockProduct(PRODUCT_ID_A), 1, 10.0);
			Item duplicate = mockItem(mockProduct(PRODUCT_ID_A), 4, 10.0);

			order.addItem(existing);
			order.addItem(duplicate);

			assertEquals(1, order.getItems().size());
			assertEquals(5, existing.getQuantity());
		}

		@Test
		@DisplayName("Mismo producto y price mayor: se incrementa la quantity y se queda el price más alto")
		void sameProductHigherPriceKeepsHighestPrice() throws Exception {
			Item existing = mockItem(PRODUCT_ID_A, 2, 10.0);
			Item moreExpensive = mockItem(PRODUCT_ID_A, 3, 15.0);

			order.addItem(existing);
			order.addItem(moreExpensive);

			assertEquals(1, order.getItems().size());
			assertSame(existing, order.getItems().get(0));
			assertEquals(5, existing.getQuantity());
			assertEquals(15.0, existing.getPrice());
		}

		@Test
		@DisplayName("Mismo producto y price menor: se incrementa la quantity y se mantiene el price más alto")
		void sameProductLowerPriceKeepsHighestPrice() throws Exception {
			Item existing = mockItem(PRODUCT_ID_A, 2, 15.0);
			Item cheaper = mockItem(PRODUCT_ID_A, 3, 10.0);

			order.addItem(existing);
			order.addItem(cheaper);

			assertEquals(1, order.getItems().size());
			assertSame(existing, order.getItems().get(0));
			assertEquals(5, existing.getQuantity());
			assertEquals(15.0, existing.getPrice());
		}

		@Test
		@DisplayName("Al fusionar items no se modifica el item recibido")
		void mergedIncomingItemIsNotModified() throws Exception {
			Item existing = mockItem(PRODUCT_ID_A, 2, 10.0);
			Item incoming = mockItem(PRODUCT_ID_A, 3, 15.0);

			order.addItem(existing);
			order.addItem(incoming);

			verify(incoming, never()).setQuantity(anyInt());
			verify(incoming, never()).setPrice(anyDouble());
			assertFalse(order.getItems().contains(incoming));
		}

		@Test
		@DisplayName("Varias fusiones sucesivas acumulan la quantity y conservan el price máximo")
		void successiveMergesAccumulate() throws Exception {
			Item existing = mockItem(PRODUCT_ID_A, 1, 10.0);

			order.addItem(existing);
			order.addItem(mockItem(PRODUCT_ID_A, 2, 30.0));
			order.addItem(mockItem(PRODUCT_ID_A, 3, 20.0));

			assertEquals(1, order.getItems().size());
			assertEquals(6, existing.getQuantity());
			assertEquals(30.0, existing.getPrice());
		}

		@Test
		@DisplayName("La fusión afecta solo al item del mismo producto")
		void mergeOnlyAffectsMatchingProduct() throws Exception {
			Item itemA = mockItem(PRODUCT_ID_A, 1, 10.0);
			Item itemB = mockItem(PRODUCT_ID_B, 1, 20.0);
			order.addItem(itemA);
			order.addItem(itemB);

			order.addItem(mockItem(PRODUCT_ID_B, 2, 25.0));

			assertEquals(2, order.getItems().size());
			assertEquals(1, itemA.getQuantity());
			assertEquals(10.0, itemA.getPrice());
			assertEquals(3, itemB.getQuantity());
			assertEquals(25.0, itemB.getPrice());
		}

		@Test
		@DisplayName("Tras vaciar la order, añadir un item vuelve a poner el status en UNCONFIRMED")
		void addingAfterEmptyingSetsUnconfirmedAgain() throws Exception {
			Item item = mockItem(PRODUCT_ID_A, 1, 10.0);
			order.addItem(item);
			order.removeItem(item);
			assertNull(order.getStatus());

			order.addItem(mockItem(PRODUCT_ID_B, 1, 10.0));

			assertEquals(Status.UNCONFIRMED, order.getStatus());
		}
	}

	/*
	 * removeItem
	 */

	@Nested
	@DisplayName("removeItem")
	class RemoveItem {

		@Test
		@DisplayName("El item se elimina de la lista de items")
		void itemIsRemovedFromList() throws Exception {
			Item itemA = mockItem(PRODUCT_ID_A, 1, 10.0);
			Item itemB = mockItem(PRODUCT_ID_B, 1, 10.0);
			order.addItem(itemA);
			order.addItem(itemB);

			order.removeItem(itemA);

			assertEquals(1, order.getItems().size());
			assertFalse(order.getItems().contains(itemA));
			assertSame(itemB, order.getItems().get(0));
		}

		@Test
		@DisplayName("Si quedan items tras eliminar, el status sigue siendo UNCONFIRMED")
		void statusRemainsUnconfirmedWhenItemsRemain() throws Exception {
			Item itemA = mockItem(PRODUCT_ID_A, 1, 10.0);
			order.addItem(itemA);
			order.addItem(mockItem(PRODUCT_ID_B, 1, 10.0));

			order.removeItem(itemA);

			assertEquals(Status.UNCONFIRMED, order.getStatus());
		}

		@Test
		@DisplayName("Si la lista queda vacía, el status pasa a null")
		void statusBecomesNullWhenListIsEmptied() throws Exception {
			Item item = mockItem(PRODUCT_ID_A, 1, 10.0);
			order.addItem(item);

			order.removeItem(item);

			assertTrue(order.getItems().isEmpty());
			assertNull(order.getStatus());
		}

		@Test
		@DisplayName("Eliminar todos los items uno a uno deja la lista vacía y el status null")
		void removingAllItemsOneByOne() throws Exception {
			Item itemA = mockItem(PRODUCT_ID_A, 1, 10.0);
			Item itemB = mockItem(PRODUCT_ID_B, 1, 10.0);
			order.addItem(itemA);
			order.addItem(itemB);

			order.removeItem(itemB);
			order.removeItem(itemA);

			assertTrue(order.getItems().isEmpty());
			assertNull(order.getStatus());
		}

		@Test
		@DisplayName("Eliminar de una order vacía lanza NonExistingItemException")
		void removingFromEmptyOrderThrows() {
			Item item = mockItem(PRODUCT_ID_A, 1, 10.0);

			assertThrows(NonExistingItemException.class, () -> order.removeItem(item));
		}

		@Test
		@DisplayName("Eliminar un item que no está en la lista lanza NonExistingItemException")
		void removingNonExistingItemThrows() throws Exception {
			order.addItem(mockItem(PRODUCT_ID_A, 1, 10.0));
			Item notInOrder = mockItem(PRODUCT_ID_B, 1, 10.0);

			assertThrows(NonExistingItemException.class, () -> order.removeItem(notInOrder));
		}

		@Test
		@DisplayName("Un intento fallido de eliminar no modifica la lista ni el status")
		void failedRemovalLeavesOrderUnchanged() throws Exception {
			Item existing = mockItem(PRODUCT_ID_A, 1, 10.0);
			order.addItem(existing);

			assertThrows(NonExistingItemException.class,
					() -> order.removeItem(mockItem(PRODUCT_ID_B, 1, 10.0)));

			assertEquals(1, order.getItems().size());
			assertSame(existing, order.getItems().get(0));
			assertEquals(Status.UNCONFIRMED, order.getStatus());
		}

		@Test
		@DisplayName("Eliminar dos veces el mismo item lanza NonExistingItemException la segunda vez")
		void removingTwiceThrows() throws Exception {
			Item item = mockItem(PRODUCT_ID_A, 1, 10.0);
			order.addItem(item);
			order.removeItem(item);

			assertThrows(NonExistingItemException.class, () -> order.removeItem(item));
		}

		@Test
		@DisplayName("Un item fusionado (mismo producto) se puede eliminar con el item que se añadió después")
		void mergedItemCanBeRemovedWithLaterItem() throws Exception {
			Product product = mockProduct(PRODUCT_ID_A);
			Item existing = mockItem(product, 1, 10.0);
			Item merged = mockItem(product, 2, 10.0);
			order.addItem(existing);
			order.addItem(merged);

			order.removeItem(merged);

			assertTrue(order.getItems().isEmpty());
			assertNull(order.getStatus());
		}

		@Test
		@DisplayName("Se puede retirar un item de una order PLACED")
		void itemCanBeRemovedFromPlacedOrder() throws Exception {
			Item itemA = mockItem(PRODUCT_ID_A, 1, 10.0);
			Item itemB = mockItem(PRODUCT_ID_B, 1, 10.0);
			order.addItem(itemA);
			order.addItem(itemB);
			order.setStatus(Status.PLACED);

			order.removeItem(itemA);

			assertEquals(1, order.getItems().size());
			assertSame(itemB, order.getItems().get(0));
		}
	}
}
