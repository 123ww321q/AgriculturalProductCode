package edu.tianshang.agriculturalproductcode.repository;

import edu.tianshang.agriculturalproductcode.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, String> {
}