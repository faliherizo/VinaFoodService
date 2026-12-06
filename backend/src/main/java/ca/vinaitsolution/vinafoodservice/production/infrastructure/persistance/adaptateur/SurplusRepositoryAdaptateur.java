package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Surplus;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.SurplusRepository;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.mappeur.ProductionPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Registre des surplus du tenant (ADR 0009), en ajout seul. */
@Repository
public class SurplusRepositoryAdaptateur implements SurplusRepository {

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public SurplusRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Surplus surplus) {
        portee.appliquer(surplus.locataire());
        entites.persist(ProductionPersistanceMappeur.surplus(surplus));
        entites.flush();
    }
}
