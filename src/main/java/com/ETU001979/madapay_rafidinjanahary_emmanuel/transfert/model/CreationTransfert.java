package com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;

@Entity
@Table(name = "creations_transfert")
public class CreationTransfert {

    @Id
    @Column(length = 64)
    private String cle;
    @Getter
    @ManyToOne(optional = false)
    @JoinColumn(name = "transfert_id")
    private Transfert transfert;

    protected CreationTransfert() {
    }

    public CreationTransfert(String cle, Transfert transfert) {
        this.cle = cle;
        this.transfert = transfert;
    }

}
