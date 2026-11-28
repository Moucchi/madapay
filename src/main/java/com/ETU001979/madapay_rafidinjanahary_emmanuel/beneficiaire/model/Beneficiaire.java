package com.ETU001979.madapay_rafidinjanahary_emmanuel.beneficiaire.model;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.model.Compte;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.*;
import org.hibernate.proxy.HibernateProxy;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "beneficiaires", uniqueConstraints = @UniqueConstraint(columnNames = {"compte_id", "telephone"}))
@Getter
@Setter
@ToString
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class Beneficiaire {

    public static final int NOM_MIN = 2;
    public static final int NOM_MAX = 80;
    public static final String MESSAGE_NOM =
            "Le nom doit contenir entre " + NOM_MIN + " et " + NOM_MAX + " caractères.";

    @Id
    private UUID id;
    @Column(name = "compte_id", nullable = false)
    private UUID compteId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "compte_id", insertable = false, updatable = false)
    @ToString.Exclude
    private Compte compte;
    @Column(nullable = false, length = NOM_MAX)
    private String nom;
    @Column(nullable = false, length = 10)
    private String telephone;
    @Column(nullable = false)
    private Instant creeLe;
    private long revision;

    public String version() {
        return id + "-" + revision;
    }

    public static boolean nomValide(Object valeur) {
        return valeur instanceof String s && !s.isBlank() && s.length() >= NOM_MIN && s.length() <= NOM_MAX;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null) return false;
        Class<?> oEffectiveClass = o instanceof HibernateProxy ? ((HibernateProxy) o).getHibernateLazyInitializer().getPersistentClass() : o.getClass();
        Class<?> thisEffectiveClass = this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass() : this.getClass();
        if (thisEffectiveClass != oEffectiveClass) return false;
        Beneficiaire that = (Beneficiaire) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass().hashCode() : getClass().hashCode();
    }
}
