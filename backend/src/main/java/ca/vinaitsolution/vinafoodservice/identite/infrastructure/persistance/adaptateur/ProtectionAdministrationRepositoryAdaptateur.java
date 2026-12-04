package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ProtectionAdministration;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ProtectionAdministrationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PreuveSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.ProtectionAdministrationDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.ProtectionAdministrationJpa;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Protection de l'administration du tenant (ENF-10) sur Spring Data JPA (ADR 0009) : une ligne par tenant, remplacée par fusion. */
@Repository
public class ProtectionAdministrationRepositoryAdaptateur implements ProtectionAdministrationRepository {

    private final ProtectionAdministrationDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ProtectionAdministrationRepositoryAdaptateur(ProtectionAdministrationDepot depot, EntityManager entites,
                                                        PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProtectionAdministration> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findById(locataire.valeur()).map(ligne -> new ProtectionAdministration(locataire, ligne.secondFacteurExige(),
                new PreuveSecondFacteur(ligne.preuve())));
    }

    @Override
    @Transactional
    public void enregistrer(ProtectionAdministration protection) {
        portee.appliquer(protection.locataire());
        entites.merge(new ProtectionAdministrationJpa(protection.locataire().valeur(), protection.secondFacteurExige(),
                protection.preuve().valeur()));
    }
}
