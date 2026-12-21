package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Locataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.CodeLocataireDejaUtilise;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.LocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot.LocataireDepot;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur.LocataireMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Écritures de la console plateforme : portée plateforme (ADR 0011), unicité du code garantie par la base. */
@Repository
public class LocataireRepositoryAdaptateur implements LocataireRepository {

    private final LocataireDepot depot;
    private final EntityManager entites;
    private final PorteePlateforme portee;

    public LocataireRepositoryAdaptateur(LocataireDepot depot, EntityManager entites, PorteePlateforme portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Locataire locataire) {
        portee.appliquer();
        try {
            entites.persist(LocataireMappeur.enregistrement(locataire));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, CodeLocataireDejaUtilise::new);
        }
    }

    @Override
    @Transactional
    public void mettreAJour(Locataire locataire) {
        portee.appliquer();
        depot.definirSuspension(locataire.id().valeur(), LocataireMappeur.motif(locataire));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Locataire> charger(LocataireId id) {
        portee.appliquer();
        return depot.parIdentifiant(id.valeur()).map(LocataireMappeur::locataire);
    }
}
