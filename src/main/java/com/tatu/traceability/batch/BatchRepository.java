package com.tatu.traceability.batch;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BatchRepository extends JpaRepository<Batch, Integer> {

    Optional<Batch> findByIdAndActiveTrue(Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Batch b where b.id = :id and b.active = true")
    Optional<Batch> findActiveByIdForUpdate(Integer id);

    List<Batch> findAllByActiveTrue();

    List<Batch> findByProductId(Integer productId);

    boolean existsByProductId(Integer productId);

    @Query("select distinct b.product.id from Batch b")
    List<Integer> findProductIdsWithBatches();

    boolean existsBySupplier_Id(Integer supplierId);

    @Query("select b from Batch b left join fetch b.supplier left join fetch b.product where b.active = true")
    List<Batch> findAllWithSupplierAndProduct();

}
