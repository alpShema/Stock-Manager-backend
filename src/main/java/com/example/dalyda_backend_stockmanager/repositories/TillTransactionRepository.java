package com.example.dalyda_backend_stockmanager.repositories;

import com.example.dalyda_backend_stockmanager.entities.Currency;
import com.example.dalyda_backend_stockmanager.entities.TillTransaction;
import com.example.dalyda_backend_stockmanager.entities.TillTransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TillTransactionRepository extends JpaRepository<TillTransaction, UUID> {
    Page<TillTransaction> findAllByOrderByTransactionDateDesc(Pageable pageable);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM TillTransaction t WHERE t.currency = :currency AND t.type IN :inTypes")
    BigDecimal sumAmountByCurrencyAndTypeIn(@Param("currency") Currency currency, @Param("inTypes") List<TillTransactionType> inTypes);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM TillTransaction t WHERE t.currency = :currency AND t.type IN :outTypes")
    BigDecimal sumAmountByCurrencyAndTypeOut(@Param("currency") Currency currency, @Param("outTypes") List<TillTransactionType> outTypes);

    List<TillTransaction> findTop5ByOrderByTransactionDateDesc();

    Optional<TillTransaction> findBySaleId(UUID saleId);
}
