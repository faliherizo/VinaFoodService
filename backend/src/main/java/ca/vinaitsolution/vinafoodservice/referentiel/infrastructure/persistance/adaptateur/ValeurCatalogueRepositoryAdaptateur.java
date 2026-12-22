package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CodeCatalogueDejaUtilise;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.ValeurCatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.depot.ValeurCatalogueDepot;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur.CataloguePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** La clé étrangère composite (tenant, catalogue) interdit de rattacher une valeur au catalogue d'un autre tenant. */
@Repository
public class ValeurCatalogueRepositoryAdaptateur implements ValeurCatalogueRepository {

    private final ValeurCatalogueDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final CataloguePersistanceMappeur mappeur;

    public ValeurCatalogueRepositoryAdaptateur(ValeurCatalogueDepot depot, EntityManager entites, PorteeLocataire portee,
                                               CataloguePersistanceMappeur mappeur) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
        this.mappeur = mappeur;
    }

    @Override
    @Transactional
    public void ajouter(ValeurCatalogue valeur) {
        portee.appliquer(valeur.locataire());
        try {
            entites.persist(mappeur.jpa(valeur));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, () -> new CodeCatalogueDejaUtilise(CodeCatalogueDejaUtilise.VALEUR));
        }
    }

    @Override
    @Transactional
    public void mettreAJour(ValeurCatalogue valeur) {
        portee.appliquer(valeur.locataire());
        depot.modifier(mappeur.jpa(valeur));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ValeurCatalogue> charger(LocataireId locataire, ValeurCatalogueId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(mappeur::valeur);
    }
}
