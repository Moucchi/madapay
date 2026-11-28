package com.ETU001979.madapay_rafidinjanahary_emmanuel.retrait;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RetraitRepository extends JpaRepository<Retrait, UUID> {

    @Query("select r.compteSourceId from Retrait r where r.code = :code")
    Optional<UUID> findCompteSourceIdByCode(UUID code);

    Optional<Retrait> findByCode(UUID code);

    Optional<Retrait> findByCompteSourceIdAndCleIdempotence(UUID compteSourceId, String cleIdempotence);

    @Query("select r.code from Retrait r where r.statut = :statut and r.expireLe <= :maintenant")
    List<UUID> findCodesAEcheance(Retrait.Statut statut, Instant maintenant);

    @Query("""
            select coalesce(sum(r.montant), 0) from Retrait r
            where r.compteSourceId = :compteId and r.creeLe >= :debut and r.creeLe < :fin
            and (r.statut = :valide or (r.statut = :enAttente and r.expireLe > :maintenant))
            """)
    long sommePourPlafond(UUID compteId, Instant debut, Instant fin, Instant maintenant,
                          Retrait.Statut valide, Retrait.Statut enAttente);
}
