package com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.repository;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.model.Transfert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransfertRepository extends JpaRepository<Transfert, UUID> {

    @Query("select t.compteSourceId from Transfert t where t.id = :id")
    Optional<UUID> findCompteSourceId(UUID id);

    List<Transfert> findAllByCompteSourceId(UUID compteSourceId);
}
