package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Attribution;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AttributionDejaExistante;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributionId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.AttributionDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.mappeur.IdentitePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** L'index unique (utilisateur, rôle, portée) tranche les attributions concurrentes en double. */
@Repository
public class AttributionRepositoryAdaptateur implements AttributionRepository {

    private final AttributionDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public AttributionRepositoryAdaptateur(AttributionDepot depot, EntityManager entites,
                                           PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Attribution attribution) {
        portee.appliquer(attribution.locataire());
        try {
            entites.persist(IdentitePersistanceMappeur.enregistrement(attribution));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, AttributionDejaExistante::new);
        }
    }

    @Override
    @Transactional
    public void retirer(Attribution attribution) {
        portee.appliquer(attribution.locataire());
        depot.deleteById(attribution.id().valeur());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Attribution> charger(LocataireId locataire, AttributionId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(IdentitePersistanceMappeur::attribution);
    }
}
