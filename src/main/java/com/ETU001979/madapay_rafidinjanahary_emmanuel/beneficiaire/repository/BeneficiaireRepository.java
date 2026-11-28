package com.ETU001979.madapay_rafidinjanahary_emmanuel.beneficiaire.repository;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.beneficiaire.model.Beneficiaire;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BeneficiaireRepository extends JpaRepository<Beneficiaire, UUID> {

    List<Beneficiaire> findAllByCompteIdOrderByCreeLeAscIdAsc(UUID compteId);

    Optional<Beneficiaire> findByCompteIdAndId(UUID compteId, UUID id);

    boolean existsByCompteIdAndTelephone(UUID compteId, String telephone);

    boolean existsByCompteIdAndTelephoneAndIdNot(UUID compteId, String telephone, UUID idExclu);

    @Modifying
    @Query("delete from Beneficiaire b where b.compteId = :compteId and b.id = :id")
    int supprimer(UUID compteId, UUID id);
}
