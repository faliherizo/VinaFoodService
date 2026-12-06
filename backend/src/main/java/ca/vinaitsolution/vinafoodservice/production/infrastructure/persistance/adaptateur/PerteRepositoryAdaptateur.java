package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Perte;
import ca.vinaitsolution.vinafoodservice.production.domaine.exception.PerteDejaCorrigee;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.PerteRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PerteId;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot.PerteDepot;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.mappeur.ProductionPersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Registre des pertes du tenant (ADR 0009), en ajout seul. Deux corrections simultanées de la même perte : la contrainte d'unicité
 * {@code perte_correction_uk} refuse la seconde, rendue comme {@link PerteDejaCorrigee}.
 */
@Repository
public class PerteRepositoryAdaptateur implements PerteRepository {

    static final String CORRECTION_UNIQUE = "perte_correction_uk";

    private final PerteDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public PerteRepositoryAdaptateur(PerteDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Perte> parId(LocataireId locataire, PerteId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(ProductionPersistanceMappeur::perte);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean estCorrigee(LocataireId locataire, PerteId id) {
        portee.appliquer(locataire);
        return depot.existsByLocataireIdAndCorrigeId(locataire.valeur(), id.valeur());
    }

    @Override
    @Transactional
    public void ajouter(Perte perte) {
        portee.appliquer(perte.locataire());
        try {
            entites.persist(ProductionPersistanceMappeur.perte(perte));
            entites.flush();
        } catch (PersistenceException refus) {
            if (perte.correction().isPresent() && String.valueOf(causePremiere(refus).getMessage()).contains(CORRECTION_UNIQUE)) {
                throw new PerteDejaCorrigee();
            }
            throw refus;
        }
    }

    private static Throwable causePremiere(Throwable erreur) {
        Throwable cause = erreur;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }
}
