package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.TaxeLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.TaxeVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Taxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.CodeTaxeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.TaxeRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TaxeId;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot.TaxeDepot;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur.TaxeMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Taxes de la plateforme sur Spring Data JPA (ADR 0009), en portée plateforme (ADR 0021). */
@Repository
public class TaxeRepositoryAdaptateur implements TaxeRepository, TaxeLecture {

    private final TaxeDepot depot;
    private final EntityManager entites;
    private final PorteePlateforme portee;

    public TaxeRepositoryAdaptateur(TaxeDepot depot, EntityManager entites, PorteePlateforme portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Taxe taxe) {
        portee.appliquer();
        try {
            entites.persist(TaxeMappeur.enregistrement(taxe));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, CodeTaxeDejaUtilise::new);
        }
    }

    @Override
    @Transactional
    public void mettreAJour(Taxe taxe) {
        portee.appliquer();
        entites.merge(TaxeMappeur.enregistrement(taxe));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Taxe> charger(TaxeId id) {
        portee.appliquer();
        return depot.findById(id.valeur()).map(TaxeMappeur::taxe);
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<TaxeVue> toutes() {
        portee.appliquer();
        return depot.findAllByOrderByOrdreAscCodeAsc(Limit.of(ReferentielBorne.MAXIMUM)).stream().map(TaxeMappeur::vue).toList();
    }
}
