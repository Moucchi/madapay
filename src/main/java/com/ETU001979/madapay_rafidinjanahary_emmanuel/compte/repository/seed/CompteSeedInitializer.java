package com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.repository.seed;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.repository.CompteRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;

@Component
public class CompteSeedInitializer implements ApplicationRunner {

    private final CompteSeedLoader seedLoader;
    private final CompteRepository comptes;

    public CompteSeedInitializer(CompteSeedLoader seedLoader, CompteRepository comptes) {
        this.seedLoader = seedLoader;
        this.comptes = comptes;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var jeuDeDonnees = seedLoader.charger();
        comptes.verrouillerChargementInitial();
        var cles = new HashSet<>(comptes.listerCles());
        comptes.saveAll(jeuDeDonnees.stream().filter(compte -> cles.add(compte.getCle())).toList());
    }
}
