package com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.repository;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.model.CreationTransfert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CreationTransfertRepository extends JpaRepository<CreationTransfert, String> {

    @Query(value = "SELECT 1 FROM pg_advisory_xact_lock(hashtextextended(:cle, 0))", nativeQuery = true)
    int verrouillerCle(String cle);
}
