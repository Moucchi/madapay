package com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.repository;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.model.Compte;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CompteRepository extends JpaRepository<Compte, UUID> {

    List<Compte> findAllByOrderByTelephoneAsc();

    Optional<Compte> findByTelephone(String telephone);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Compte c where c.id = :id")
    Optional<Compte> findByIdPourModification(UUID id);

    @Modifying
    @Query(value = "LOCK TABLE comptes IN SHARE ROW EXCLUSIVE MODE", nativeQuery = true)
    void verrouillerChargementInitial();

    @Query("select c.cle from Compte c")
    List<String> listerCles();
}
