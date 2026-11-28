package com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.model;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.exception.SoldeInsuffisantException;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.proxy.HibernateProxy;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "comptes")
@Getter
@Setter
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Compte {
    @Id
    private UUID id;
    @Column(nullable = false, unique = true)
    private String cle;
    @Column(nullable = false, unique = true, length = 10)
    private String telephone;
    @Column(nullable = false)
    private String titulaire;
    @Column(nullable = false, length = 4)
    @ToString.Exclude
    private String codePin;
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Role role;
    private long solde;
    private long plafondJournalier;
    @Column(nullable = false)
    private Instant creeLe;

    public boolean peutDebiter(long montant) {
        return montant <= solde;
    }

    public void debiter(long montant) {
        if (!peutDebiter(montant)) {
            throw new SoldeInsuffisantException(solde, montant);
        }
        solde -= montant;
    }

    public void crediter(long montant) {
        solde += montant;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null) return false;
        Class<?> oEffectiveClass = o instanceof HibernateProxy ? ((HibernateProxy) o).getHibernateLazyInitializer().getPersistentClass() : o.getClass();
        Class<?> thisEffectiveClass = this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass() : this.getClass();
        if (thisEffectiveClass != oEffectiveClass) return false;
        Compte compte = (Compte) o;
        return getId() != null && Objects.equals(getId(), compte.getId());
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass().hashCode() : getClass().hashCode();
    }
}
