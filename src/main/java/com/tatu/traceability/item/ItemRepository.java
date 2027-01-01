package com.tatu.traceability.item;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.List;

public interface ItemRepository extends JpaRepository<Item, Long> {

    interface LocationProductCount {
        Integer getLocationId();
        long getProductCount();
    }

    List<Item> findByProductId(Integer productId);

    boolean existsByProductId(Integer productId);

    @Query("select distinct i.product.id from Item i")
    List<Integer> findProductIdsWithItems();

    List<Item> findByBatchId(Integer batchId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Item i where i.batch.id = :batchId")
    List<Item> findByBatchIdForUpdate(@Param("batchId") Integer batchId);

    List<Item> findByProductIdAndActiveTrue(Integer productId);

    List<Item> findByBatchIdAndActiveTrue(Integer batchId);

    List<Item> findAllByActiveTrue();

    @EntityGraph(attributePaths = {"product", "batch.product", "batch.supplier", "location", "qr"})
    @Query("select i from Item i where i.active = true")
    List<Item> findAllActiveForLite();

    java.util.Optional<Item> findByIdAndActiveTrue(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Item i where i.id = :id and i.active = true")
    java.util.Optional<Item> findActiveByIdForUpdate(@Param("id") Long id);

    long countByBatchId(Integer batchId);

    @Query("""
            select i.location.id as locationId, count(distinct i.product.id) as productCount
            from Item i
            where i.active = true and i.location is not null
            group by i.location.id
            """)
    List<LocationProductCount> countActiveProductsByLocation();

    @Query("""
            select count(distinct i.product.id) from Item i
            where i.active = true and i.location.id = :locationId
            """)
    long countActiveProductsAtLocation(@Param("locationId") Integer locationId);

    boolean existsByLocationId(Integer locationId);
}
