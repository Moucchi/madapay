package com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.model;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.model.Compte;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.proxy.HibernateProxy;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "transferts", indexes = @Index(name = "transferts_compte_source_idx", columnList = "compte_source_id"))
@Getter
@Setter
@ToString
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class Transfert {
    @Id
    private UUID id;
    @Column(name = "compte_source_id", nullable = false)
    private UUID compteSourceId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "compte_source_id", insertable = false, updatable = false)
    @lombok.EqualsAndHashCode.Exclude
    @lombok.ToString.Exclude
    private Compte compteSource;
    // Le transfert conserve l’identifiant même si le bénéficiaire est supprimé.
    @Column(nullable = false)
    private UUID beneficiaireId;
    private long montant;
    private long frais;
    private long totalDebite;
    @Column(length = 140)
    private String motif;
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private TransfertStatut statut;
    @Column(nullable = false)
    private Instant creeLe;
    @Column(name = "mis_a_jour_le")
    private Instant misAJourLe;
    @Column(length = 140)
    private String raisonAnnulation;

    public String version(TransfertStatut statutCourant) {
        return id + "-" + statutCourant;
    }

    public TransfertStatut statutA(Instant maintenant, Duration fenetreAnnulation) {
        if (statut == TransfertStatut.EN_ATTENTE && !maintenant.isBefore(creeLe.plus(fenetreAnnulation))) {
            return TransfertStatut.REUSSIE;
        }
        return statut;
    }

    public boolean comptePourLePlafond() {
        return statut != TransfertStatut.ANNULEE && statut != TransfertStatut.ECHOUEE;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null) return false;
        Class<?> oEffectiveClass = o instanceof HibernateProxy ? ((HibernateProxy) o).getHibernateLazyInitializer().getPersistentClass() : o.getClass();
        Class<?> thisEffectiveClass = this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass() : this.getClass();
        if (thisEffectiveClass != oEffectiveClass) return false;
        Transfert transfert = (Transfert) o;
        return getId() != null && Objects.equals(getId(), transfert.getId());
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass().hashCode() : getClass().hashCode();
    }
}
