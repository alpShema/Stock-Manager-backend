package com.example.dalyda_backend_stockmanager.repositories;

import com.example.dalyda_backend_stockmanager.entities.Sales;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface SalesRepository extends JpaRepository<Sales, UUID> {

    @Query("SELECT SUM(s.quantity) FROM Sales s WHERE s.date BETWEEN :startDate AND :endDate")
    Long getWeeklySales(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT SUM(s.totalPrice) FROM Sales s WHERE s.date BETWEEN :startDate AND :endDate")
    BigDecimal getWeeklySalesValue(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    List<Sales> findTop5ByOrderByDateDesc();

    @Query("SELECT SUM(s.quantity) FROM Sales s WHERE s.date = :today")
    Long getTodaySalesCount(@Param("today") LocalDate today);

    @Query("SELECT SUM(s.totalPrice) FROM Sales s WHERE s.date = :today")
    BigDecimal getTodaySalesAmount(@Param("today") LocalDate today);

    Page<Sales> findAllByOrderByDateDesc(Pageable pageable);

    @Query("SELECT s FROM Sales s WHERE " +
           "('' = COALESCE(:name, '') OR LOWER(s.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
           "('' = COALESCE(:containerName, '') OR LOWER(s.containerName) LIKE LOWER(CONCAT('%', :containerName, '%'))) AND " +
           "s.date >= :startDate AND s.date <= :endDate")
    Page<Sales> searchSales(@Param("name") String name,
                            @Param("containerName") String containerName,
                            @Param("startDate") LocalDate startDate,
                            @Param("endDate") LocalDate endDate,
                            Pageable pageable);

    @Query("SELECT s FROM Sales s WHERE s.date BETWEEN :startDate AND :endDate ORDER BY s.date DESC")
    List<Sales> findByDateBetween(@Param("startDate") LocalDate startDate,
                                  @Param("endDate") LocalDate endDate);

    @Query("SELECT s FROM Sales s WHERE s.date BETWEEN :startDate AND :endDate AND (:user IS NULL OR s.recordedBy = :user) ORDER BY s.date DESC")
    List<Sales> findByDateBetweenAndUser(@Param("startDate") LocalDate startDate,
                                         @Param("endDate") LocalDate endDate,
                                         @Param("user") String user);

    @Query("SELECT s FROM Sales s WHERE LOWER(s.code) = LOWER(:code) ORDER BY s.date DESC")
    List<Sales> findAllByCode(@Param("code") String code);

    @Query("SELECT s FROM Sales s WHERE LOWER(s.code) = LOWER(:code) ORDER BY s.date DESC")
    Page<Sales> findAllByCode(@Param("code") String code, Pageable pageable);
}
