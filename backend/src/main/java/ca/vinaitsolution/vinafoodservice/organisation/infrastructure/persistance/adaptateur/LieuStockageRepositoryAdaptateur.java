package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.LieuStockage;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.LieuStockageRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeLieuId;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.sql.OrganisationSql;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;

/** La clé étrangère composite (tenant, site) interdit de rattacher un lieu de stockage au site d'un autre tenant. */
@Repository
public class LieuStockageRepositoryAdaptateur implements LieuStockageRepository {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public LieuStockageRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(LieuStockage lieu) {
        portee.appliquer(lieu.locataire());
        try {
            jdbc.sql(OrganisationSql.INSERTION_LIEU_STOCKAGE)
                    .param("locataire", lieu.locataire().valeur()).param("id", lieu.id().valeur())
                    .param("installation", lieu.installation().valeur())
                    .param("code", lieu.description().code().valeur())
                    .param("nom", lieu.description().nom().valeur())
                    .param("type", lieu.type().map(TypeLieuId::valeur).orElse(null), Types.OTHER)
                    .update();
        } catch (DuplicateKeyException exception) {
            throw new CodeDejaUtilise(CodeDejaUtilise.LIEU_STOCKAGE);
        }
    }
}
