package com.re.cartservicecomplextesting.service;

import com.re.cartservicecomplextesting.model.CartItem;
import com.re.cartservicecomplextesting.model.Product;
import com.re.cartservicecomplextesting.model.ShoppingCart;
import com.re.cartservicecomplextesting.repository.CartRepository;
import com.re.cartservicecomplextesting.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;

@Service
public class ShoppingCartService {

    private final ProductRepository productRepository;
    private final CartRepository cartRepository;

    public ShoppingCartService(ProductRepository productRepository, CartRepository cartRepository) {
        this.productRepository = productRepository;
        this.cartRepository = cartRepository;
    }

    public ShoppingCart addProductToCart(Long userId, Long productId, int quantity) {
        validatePositiveQuantity(quantity);
        Product product = findProductOrThrow(productId);

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> new ShoppingCart(userId));

        CartItem item = cart.findItemByProductId(productId)
                .orElseGet(() -> {
                    CartItem newItem = new CartItem(productId, product.getName(), product.getPrice(), 0);
                    cart.getItems().add(newItem);
                    return newItem;
                });

        int requestedQuantity = item.getQuantity() + quantity;
        validateEnoughStock(product, requestedQuantity);
        applyCurrentProductSnapshot(item, product, requestedQuantity);

        return cartRepository.save(cart);
    }

    public ShoppingCart updateProductQuantity(Long userId, Long productId, int quantity) {
        validatePositiveQuantity(quantity);
        Product product = findProductOrThrow(productId);
        validateEnoughStock(product, quantity);

        ShoppingCart cart = findCartOrThrow(userId);
        CartItem item = cart.findItemByProductId(productId)
                .orElseThrow(() -> new NoSuchElementException("Product is not in the cart: " + productId));

        applyCurrentProductSnapshot(item, product, quantity);

        return cartRepository.save(cart);
    }

    public ShoppingCart removeProductFromCart(Long userId, Long productId) {
        ShoppingCart cart = findCartOrThrow(userId);

        productRepository.findById(productId);
        boolean removed = cart.getItems().removeIf(item -> item.hasProductId(productId));
        if (!removed) {
            throw new NoSuchElementException("Product is not in the cart: " + productId);
        }

        return cartRepository.save(cart);
    }

    private void applyCurrentProductSnapshot(CartItem item, Product product, int quantity) {
        item.setProductId(product.getId());
        item.setProductName(product.getName());
        item.setUnitPrice(product.getPrice());
        item.setQuantity(quantity);
    }

    private ShoppingCart findCartOrThrow(Long userId) {
        return cartRepository.findByUserId(userId)
                .orElseThrow(() -> new NoSuchElementException("Cart not found for user: " + userId));
    }

    private Product findProductOrThrow(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new NoSuchElementException("Product not found: " + productId));
    }

    private void validatePositiveQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0");
        }
    }

    private void validateEnoughStock(Product product, int requestedQuantity) {
        if (product.getStockQuantity() < requestedQuantity) {
            throw new IllegalArgumentException("Insufficient stock for product: " + product.getId());
        }
    }
}
