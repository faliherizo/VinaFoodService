package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Correspondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CollisionCorrespondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CorrespondanceRemplacee;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CorrespondanceId;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.depot.CorrespondanceCodeDepot;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.CatalogueJpa;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur.CataloguePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * L'index unique partiel (correspondances non fermées) tranche les créations concurrentes ; la fermeture conditionnelle
 * ({@code effetAu is null}) tranche les remplacements concurrents.
 */
@Repository
public class CorrespondanceRepositoryAdaptateur implements CorrespondanceRepository {

    private final CorrespondanceCodeDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final CataloguePersistanceMappeur mappeur;

    public CorrespondanceRepositoryAdaptateur(CorrespondanceCodeDepot depot, EntityManager entites, PorteeLocataire portee,
                                              CataloguePersistanceMappeur mappeur) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
        this.mappeur = mappeur;
    }

    @Override
    @Transactional
    public void ajouter(Correspondance correspondance) {
        portee.appliquer(correspondance.locataire());
        inserer(correspondance);
    }

    @Override
    @Transactional
    public void remplacer(Correspondance fermee, Correspondance remplacante) {
        portee.appliquer(fermee.locataire());
        int fermees = depot.fermer(new CatalogueJpa.Cle(fermee.locataire().valeur(), fermee.id().valeur()),
                fermee.periode().effetAu().orElseThrow());
        if (fermees == 0) {
            throw new CorrespondanceRemplacee();
        }
        inserer(remplacante);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Correspondance> charger(LocataireId locataire, CorrespondanceId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(mappeur::correspondance);
    }

    private void inserer(Correspondance correspondance) {
        try {
            entites.persist(mappeur.jpa(correspondance));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, CollisionCorrespondance::new);
        }
    }
}
