package com.ETU001979.madapay_rafidinjanahary_emmanuel.retrait;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "retraits", uniqueConstraints = @UniqueConstraint(name = "retraits_compte_cle_uk",
        columnNames = {"compte_source_id", "cle_idempotence"}), indexes = {
        @Index(name = "retraits_expiration_idx", columnList = "statut, expire_le"),
        @Index(name = "retraits_compte_idx", columnList = "compte_source_id")
})
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Retrait {

    public enum Statut { EN_ATTENTE, VALIDE, EXPIRE }

    @Id
    private UUID id;
    @Column(nullable = false, unique = true)
    private UUID code;
    @Column(name = "compte_source_id", nullable = false)
    private UUID compteSourceId;
    @Column(name = "cle_idempotence", length = 64, updatable = false)
    private String cleIdempotence;
    private long montant;
    private long frais;
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Statut statut;
    @Column(nullable = false)
    private Instant creeLe;
    @Column(name = "expire_le", nullable = false)
    private Instant expireLe;
    private Instant valideLe;

    public long totalDebite() {
        return montant + frais;
    }

    public boolean doitExpirer(Instant maintenant) {
        return statut == Statut.EN_ATTENTE && !expireLe.isAfter(maintenant);
    }
}
