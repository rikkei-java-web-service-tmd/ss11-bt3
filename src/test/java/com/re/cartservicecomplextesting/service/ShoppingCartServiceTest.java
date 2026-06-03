package com.re.cartservicecomplextesting.service;

import com.re.cartservicecomplextesting.model.CartItem;
import com.re.cartservicecomplextesting.model.Product;
import com.re.cartservicecomplextesting.model.ShoppingCart;
import com.re.cartservicecomplextesting.repository.CartRepository;
import com.re.cartservicecomplextesting.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShoppingCartServiceTest {

    private static final Long USER_ID = 10L;
    private static final Long PRODUCT_ID = 20L;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CartRepository cartRepository;

    private ShoppingCartService shoppingCartService;

    @BeforeEach
    void setUp() {
        shoppingCartService = new ShoppingCartService(productRepository, cartRepository);
    }

    @Test
    void addProductToCart_addsNewItemToExistingCart_whenStockIsEnough() {
        Product product = product("Keyboard", "120.00", 10);
        ShoppingCart cart = new ShoppingCart(USER_ID);

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShoppingCart result = shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 3);

        ArgumentCaptor<ShoppingCart> captor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(captor.capture());
        ShoppingCart savedCart = captor.getValue();

        assertEquals(result, savedCart);
        assertEquals(USER_ID, savedCart.getUserId());
        assertEquals(1, savedCart.getItems().size());
        CartItem savedItem = savedCart.getItems().getFirst();
        assertEquals(PRODUCT_ID, savedItem.getProductId());
        assertEquals("Keyboard", savedItem.getProductName());
        assertEquals(new BigDecimal("120.00"), savedItem.getUnitPrice());
        assertEquals(3, savedItem.getQuantity());
        assertEquals(new BigDecimal("360.00"), savedCart.getTotalPrice());
        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository).findByUserId(USER_ID);
    }

    @Test
    void addProductToCart_increasesExistingItemQuantity_andUsesCurrentPrice() {
        Product product = product("Keyboard Pro", "150.00", 5);
        ShoppingCart cart = new ShoppingCart(USER_ID);
        cart.getItems().add(new CartItem(PRODUCT_ID, "Keyboard", new BigDecimal("120.00"), 2));

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 3);

        ArgumentCaptor<ShoppingCart> captor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(captor.capture());
        ShoppingCart savedCart = captor.getValue();
        CartItem savedItem = savedCart.getItems().getFirst();

        assertEquals(1, savedCart.getItems().size());
        assertEquals("Keyboard Pro", savedItem.getProductName());
        assertEquals(new BigDecimal("150.00"), savedItem.getUnitPrice());
        assertEquals(5, savedItem.getQuantity());
        assertEquals(new BigDecimal("750.00"), savedCart.getTotalPrice());
    }

    @Test
    void addProductToCart_createsCart_whenUserDoesNotHaveCartYet() {
        Product product = product("Mouse", "35.50", 8);

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 2);

        ArgumentCaptor<ShoppingCart> captor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(captor.capture());
        ShoppingCart savedCart = captor.getValue();

        assertEquals(USER_ID, savedCart.getUserId());
        assertEquals(1, savedCart.getItems().size());
        assertEquals(PRODUCT_ID, savedCart.getItems().getFirst().getProductId());
        assertEquals(2, savedCart.getItems().getFirst().getQuantity());
    }

    @Test
    void addProductToCart_throwsException_whenQuantityIsNotPositive() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 0)
        );

        assertEquals("Quantity must be greater than 0", exception.getMessage());
        verifyNoInteractions(productRepository, cartRepository);
    }

    @Test
    void addProductToCart_throwsException_whenProductDoesNotExist() {
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        NoSuchElementException exception = assertThrows(
                NoSuchElementException.class,
                () -> shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 1)
        );

        assertEquals("Product not found: " + PRODUCT_ID, exception.getMessage());
        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository, never()).findByUserId(USER_ID);
        verify(cartRepository, never()).save(any());
    }

    @Test
    void addProductToCart_throwsException_whenRequestedQuantityExceedsStock() {
        Product product = product("Monitor", "220.00", 4);

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(new ShoppingCart(USER_ID)));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 5)
        );

        assertEquals("Insufficient stock for product: " + PRODUCT_ID, exception.getMessage());
        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository).findByUserId(USER_ID);
        verify(cartRepository, never()).save(any());
    }

    @Test
    void updateProductQuantity_updatesQuantityAndPrice_whenProductIsInCart() {
        Product product = product("SSD", "99.99", 10);
        ShoppingCart cart = new ShoppingCart(USER_ID);
        cart.getItems().add(new CartItem(PRODUCT_ID, "Old SSD", new BigDecimal("80.00"), 1));

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.updateProductQuantity(USER_ID, PRODUCT_ID, 4);

        ArgumentCaptor<ShoppingCart> captor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(captor.capture());
        CartItem savedItem = captor.getValue().getItems().getFirst();

        assertEquals(4, savedItem.getQuantity());
        assertEquals("SSD", savedItem.getProductName());
        assertEquals(new BigDecimal("99.99"), savedItem.getUnitPrice());
        assertEquals(new BigDecimal("399.96"), captor.getValue().getTotalPrice());
    }

    @Test
    void updateProductQuantity_throwsException_whenStockWasReducedByAnotherUser() {
        Product productAfterConcurrentPurchase = product("SSD", "99.99", 4);
        ShoppingCart cart = new ShoppingCart(USER_ID);
        cart.getItems().add(new CartItem(PRODUCT_ID, "SSD", new BigDecimal("99.99"), 5));

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(productAfterConcurrentPurchase));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> shoppingCartService.updateProductQuantity(USER_ID, PRODUCT_ID, 7)
        );

        assertEquals("Insufficient stock for product: " + PRODUCT_ID, exception.getMessage());
        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository, never()).save(any());
    }

    @Test
    void updateProductQuantity_throwsException_whenProductIsNotInCart() {
        Product product = product("SSD", "99.99", 10);
        ShoppingCart cart = new ShoppingCart(USER_ID);
        cart.getItems().add(new CartItem(999L, "Mouse", new BigDecimal("30.00"), 1));

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));

        NoSuchElementException exception = assertThrows(
                NoSuchElementException.class,
                () -> shoppingCartService.updateProductQuantity(USER_ID, PRODUCT_ID, 2)
        );

        assertEquals("Product is not in the cart: " + PRODUCT_ID, exception.getMessage());
        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository).findByUserId(USER_ID);
        verify(cartRepository, never()).save(any());
    }

    @Test
    void removeProductFromCart_removesItem_whenProductStillExists() {
        Product product = product("SSD", "99.99", 10);
        ShoppingCart cart = new ShoppingCart(USER_ID);
        cart.getItems().add(new CartItem(PRODUCT_ID, "SSD", new BigDecimal("99.99"), 2));
        cart.getItems().add(new CartItem(30L, "Mouse", new BigDecimal("30.00"), 1));

        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.removeProductFromCart(USER_ID, PRODUCT_ID);

        ArgumentCaptor<ShoppingCart> captor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(captor.capture());
        ShoppingCart savedCart = captor.getValue();

        assertEquals(1, savedCart.getItems().size());
        assertEquals(30L, savedCart.getItems().getFirst().getProductId());
        assertEquals(new BigDecimal("30.00"), savedCart.getTotalPrice());
        verify(cartRepository).findByUserId(USER_ID);
        verify(productRepository).findById(PRODUCT_ID);
    }

    @Test
    void removeProductFromCart_removesStaleCartItem_whenProductWasDeletedFromSystem() {
        ShoppingCart cart = new ShoppingCart(USER_ID);
        cart.getItems().add(new CartItem(PRODUCT_ID, "Deleted Product", new BigDecimal("50.00"), 1));

        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.removeProductFromCart(USER_ID, PRODUCT_ID);

        ArgumentCaptor<ShoppingCart> captor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(captor.capture());
        assertTrue(captor.getValue().getItems().isEmpty());
        assertEquals(new BigDecimal("0"), captor.getValue().getTotalPrice());
        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository).findByUserId(USER_ID);
    }

    private Product product(String name, String price, int stockQuantity) {
        return new Product(PRODUCT_ID, name, new BigDecimal(price), stockQuantity);
    }
}
