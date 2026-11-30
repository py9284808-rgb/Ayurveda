package com.ayurvedacare.repository;

import com.ayurvedacare.model.ClassicalForm;
import com.ayurvedacare.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    // Tenant scoped finders
    List<Product> findByBusinessIdAndArchivedFalse(Long businessId);
    Optional<Product> findByIdAndBusinessIdAndArchivedFalse(Long id, Long businessId);
    Optional<Product> findByIdAndArchivedFalse(Long id);

    // Public storefront catalog queries (published & non-archived)
    List<Product> findByBusinessIdAndPublishedTrueAndArchivedFalse(Long businessId);

    // Dynamic filtering for public storefronts (FR-09, FR-10)
    @Query("""
        SELECT p FROM Product p
        WHERE p.businessId = :businessId
          AND p.published = true
          AND p.archived = false
          AND (:category IS NULL OR LOWER(p.category) = LOWER(:category))
          AND (:dosha IS NULL OR LOWER(p.doshaSuitability) LIKE LOWER(CONCAT('%', :dosha, '%')))
          AND (:form IS NULL OR p.classicalForm = :form)
          AND (:keyword IS NULL OR (
                LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                LOWER(p.botanicalIngredients) LIKE LOWER(CONCAT('%', :keyword, '%'))
              ))
        ORDER BY p.id ASC
    """)
    List<Product> searchStorefrontProducts(
        @Param("businessId") Long businessId,
        @Param("category") String category,
        @Param("dosha") String dosha,
        @Param("form") ClassicalForm form,
        @Param("keyword") String keyword
    );

    // Low stock detection (FR-33: items < 5)
    List<Product> findByBusinessIdAndArchivedFalseAndStockQuantityLessThan(Long businessId, Integer threshold);

    // ATOMIC INVENTORY DECREMENT (Section 3.4 & FR-19)
    // Conditional update strictly executes stockQuantity = stockQuantity - qty only if stockQuantity >= qty
    // Returns number of rows updated (1 if successful, 0 if insufficient stock).
    @Modifying
    @Query("""
        UPDATE Product p
        SET p.stockQuantity = p.stockQuantity - :quantity
        WHERE p.id = :id
          AND p.businessId = :businessId
          AND p.archived = false
          AND p.stockQuantity >= :quantity
    """)
    int decrementStockAtomic(
        @Param("id") Long id,
        @Param("businessId") Long businessId,
        @Param("quantity") Integer quantity
    );

    // ATOMIC INVENTORY RESTOCK on cancellation (FR-22)
    @Modifying
    @Query("""
        UPDATE Product p
        SET p.stockQuantity = p.stockQuantity + :quantity
        WHERE p.id = :id
    """)
    int restockAtomic(
        @Param("id") Long id,
        @Param("quantity") Integer quantity
    );
}
