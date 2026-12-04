package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Region;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.RegionRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.RegionId;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.sql.OrganisationSql;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Régions sous la portée RLS du tenant : une région d'un autre tenant n'existe pas. */
@Repository
public class RegionRepositoryAdaptateur implements RegionRepository {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public RegionRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Region region) {
        portee.appliquer(region.locataire());
        try {
            jdbc.sql(OrganisationSql.INSERTION_REGION).param("locataire", region.locataire().valeur())
                    .param("id", region.id().valeur()).param("code", region.description().code().valeur())
                    .param("nom", region.description().nom().valeur()).update();
        } catch (DuplicateKeyException exception) {
            throw new CodeDejaUtilise(CodeDejaUtilise.REGION);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existe(LocataireId locataire, RegionId region) {
        portee.appliquer(locataire);
        return jdbc.sql(OrganisationSql.REGION_EXISTE).param("locataire", locataire.valeur()).param("id", region.valeur())
                .query(Boolean.class).single();
    }
}
