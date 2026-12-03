package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Unite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.UniteRepository;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.sql.OrganisationSql;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** La clé étrangère composite (tenant, installation) interdit de rattacher une unité à l'installation d'un autre tenant. */
@Repository
public class UniteRepositoryAdaptateur implements UniteRepository {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public UniteRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Unite unite) {
        portee.appliquer(unite.locataire());
        try {
            jdbc.sql(OrganisationSql.INSERTION_UNITE)
                    .param("locataire", unite.locataire().valeur()).param("id", unite.id().valeur())
                    .param("installation", unite.installation().valeur())
                    .param("code", unite.description().code().valeur())
                    .param("nom", unite.description().nom().valeur())
                    .update();
        } catch (DuplicateKeyException exception) {
            throw new CodeDejaUtilise(CodeDejaUtilise.UNITE);
        }
    }
}
