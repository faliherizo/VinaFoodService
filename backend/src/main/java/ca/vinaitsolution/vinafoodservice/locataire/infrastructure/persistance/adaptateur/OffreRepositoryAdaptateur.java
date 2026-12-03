package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.OffreLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.OffreVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Offre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.CodeOffreDejaUtilise;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.OffreRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot.OffreDepot;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur.OffreMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Catalogue des offres sur Spring Data JPA (ADR 0009), en portée plateforme (ADR 0020). */
@Repository
public class OffreRepositoryAdaptateur implements OffreRepository, OffreLecture {

    private final OffreDepot depot;
    private final EntityManager entites;
    private final PorteePlateforme portee;

    public OffreRepositoryAdaptateur(OffreDepot depot, EntityManager entites, PorteePlateforme portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Offre offre) {
        portee.appliquer();
        try {
            entites.persist(OffreMappeur.enregistrement(offre));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, CodeOffreDejaUtilise::new);
        }
    }

    @Override
    @Transactional
    public void mettreAJour(Offre offre) {
        portee.appliquer();
        entites.merge(OffreMappeur.enregistrement(offre));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Offre> charger(OffreId id) {
        portee.appliquer();
        return depot.findById(id.valeur()).map(OffreMappeur::offre);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean estAttribuee(OffreId id) {
        portee.appliquer();
        return depot.estAttribuee(id.valeur());
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<OffreVue> toutes() {
        portee.appliquer();
        return depot.findAllByOrderByCodeAsc(Limit.of(ReferentielBorne.MAXIMUM)).stream().map(OffreMappeur::vue).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OffreVue> souscrite(LocataireId locataire) {
        portee.appliquer();
        return depot.souscritePar(locataire.valeur()).map(OffreMappeur::vue);
    }
}
