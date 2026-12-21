package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.LieuStockage;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.LieuStockageRepository;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur.OrganisationPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Lieux de stockage en JPA ; la clé étrangère composite (tenant, site) interdit de rattacher un lieu au site d'un autre tenant. */
@Repository
public class LieuStockageRepositoryAdaptateur implements LieuStockageRepository {

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public LieuStockageRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(LieuStockage lieu) {
        portee.appliquer(lieu.locataire());
        try {
            entites.persist(OrganisationPersistanceMappeur.jpa(lieu));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, () -> new CodeDejaUtilise(CodeDejaUtilise.LIEU_STOCKAGE));
        }
    }
}
