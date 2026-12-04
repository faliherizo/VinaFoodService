package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ReleveLicences;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ReleveLicencesRepository;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.sql.LicencesSql;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Relevés des licences par JPA (ADR 0009, ADR 0114), dans la portée du tenant : l'idempotence est portée par la base
 * ({@code ON CONFLICT DO NOTHING} sur la clé {@code (locataire_id, jour)}), atomique même entre deux instances concurrentes.
 */
@Repository
public class ReleveLicencesRepositoryAdaptateur implements ReleveLicencesRepository {

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ReleveLicencesRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public boolean ajouter(ReleveLicences releve) {
        portee.appliquer(releve.locataire());
        return entites.createNativeQuery(LicencesSql.AJOUT_RELEVE).setParameter("locataire", releve.locataire().valeur())
                .setParameter("jour", releve.moment().jour()).setParameter("utilisateurs", releve.utilisateursActifs().valeur())
                .setParameter("sites", releve.sitesActifs().valeur()).setParameter("le", releve.moment().releveLe())
                .executeUpdate() == 1;
    }
}
