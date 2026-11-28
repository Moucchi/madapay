package com.ETU001979.madapay_rafidinjanahary_emmanuel.beneficiaire.service;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.beneficiaire.dto.BeneficiaireCreationRequest;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.beneficiaire.exception.BeneficiaireDoublonException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.beneficiaire.exception.BeneficiaireIntrouvableException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.beneficiaire.model.Beneficiaire;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.beneficiaire.repository.BeneficiaireRepository;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.service.CompteService;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.shared.validation.PreconditionVersion;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.ETU001979.madapay_rafidinjanahary_emmanuel.beneficiaire.service.BeneficiairePatchValidator.NOM;
import static com.ETU001979.madapay_rafidinjanahary_emmanuel.beneficiaire.service.BeneficiairePatchValidator.TELEPHONE;

@Service
public class BeneficiaireServiceImpl implements BeneficiaireService {

    private final BeneficiaireRepository repository;
    private final CompteService compteService;
    private final BeneficiairePatchValidator patchValidator;

    public BeneficiaireServiceImpl(BeneficiaireRepository repository,
                                   CompteService compteService,
                                   BeneficiairePatchValidator patchValidator) {
        this.repository = repository;
        this.compteService = compteService;
        this.patchValidator = patchValidator;
    }

    @Override
    @Transactional
    public Beneficiaire creer(UUID compteId, BeneficiaireCreationRequest requete) {
        compteService.verrouiller(compteId);
        verifierPasDeDoublon(compteId, requete.getTelephone(), null);

        return repository.save(Beneficiaire.builder()
                .id(UUID.randomUUID())
                .compteId(compteId)
                .nom(requete.getNom())
                .telephone(requete.getTelephone())
                .creeLe(Instant.now().truncatedTo(ChronoUnit.MICROS))
                .build());
    }

    @Override
    public List<Beneficiaire> lister(UUID compteId) {
        compteService.verifierExistence(compteId);
        return repository.findAllByCompteIdOrderByCreeLeAscIdAsc(compteId);
    }

    @Override
    public Beneficiaire lire(UUID compteId, UUID beneficiaireId) {
        compteService.verifierExistence(compteId);
        return repository.findByCompteIdAndId(compteId, beneficiaireId)
                .orElseThrow(() -> new BeneficiaireIntrouvableException(beneficiaireId));
    }

    @Override
    @Transactional
    public Beneficiaire modifier(UUID compteId, UUID beneficiaireId, Map<String, Object> patch,
                                             String ifMatch) {
        compteService.verrouiller(compteId);
        Beneficiaire beneficiaire = lire(compteId, beneficiaireId);
        PreconditionVersion.verifierIfMatch(ifMatch, beneficiaire.version());
        patchValidator.valider(patch);

        var modifie = beneficiaire.toBuilder().revision(beneficiaire.getRevision() + 1);
        if (patch.containsKey(TELEPHONE)) {
            String telephone = (String) patch.get(TELEPHONE);
            verifierPasDeDoublon(compteId, telephone, beneficiaireId);
            modifie.telephone(telephone);
        }
        if (patch.containsKey(NOM)) {
            modifie.nom((String) patch.get(NOM));
        }
        return repository.save(modifie.build());
    }

    @Override
    @Transactional
    public void supprimer(UUID compteId, UUID beneficiaireId) {
        compteService.verrouiller(compteId);
        if (repository.supprimer(compteId, beneficiaireId) == 0) {
            throw new BeneficiaireIntrouvableException(beneficiaireId);
        }
    }

    private void verifierPasDeDoublon(UUID compteId, String telephone, UUID idExclu) {
        boolean existe = idExclu == null ? repository.existsByCompteIdAndTelephone(compteId, telephone)
                : repository.existsByCompteIdAndTelephoneAndIdNot(compteId, telephone, idExclu);
        if (existe) {
            throw new BeneficiaireDoublonException(telephone);
        }
    }
}
