package com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.service;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.exception.CompteIntrouvableException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.model.Compte;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.repository.CompteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CompteServiceImpl implements CompteService {

    private final CompteRepository repository;

    public CompteServiceImpl(CompteRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Compte> lister(String telephone) {
        return telephone == null ? repository.findAllByOrderByTelephoneAsc()
                : repository.findByTelephone(telephone).stream().toList();
    }

    @Override
    public Compte lire(UUID id) {
        return repository.findById(id).orElseThrow(() -> new CompteIntrouvableException(id));
    }

    @Override
    public void verifierExistence(UUID id) {
        if (!repository.existsById(id)) {
            throw new CompteIntrouvableException(id);
        }
    }

    @Override
    public void verrouiller(UUID id) {
        lirePourModification(id);
    }

    @Override
    @Transactional
    public void debiter(UUID id, long montant) {
        Compte compte = lirePourModification(id);
        compte.debiter(montant);
    }

    @Override
    @Transactional
    public void crediter(UUID id, long montant) {
        Compte compte = lirePourModification(id);
        compte.crediter(montant);
    }

    private Compte lirePourModification(UUID id) {
        return repository.findByIdPourModification(id).orElseThrow(() -> new CompteIntrouvableException(id));
    }
}
