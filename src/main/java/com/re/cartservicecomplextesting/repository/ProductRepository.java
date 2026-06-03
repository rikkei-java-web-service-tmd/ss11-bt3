package com.re.cartservicecomplextesting.repository;

import com.re.cartservicecomplextesting.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
