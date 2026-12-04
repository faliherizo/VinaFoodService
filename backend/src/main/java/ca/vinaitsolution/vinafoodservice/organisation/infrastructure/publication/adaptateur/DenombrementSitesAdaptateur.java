package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.DenombrementSites;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.sql.OrganisationSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** Sites actifs au jour donné (VF-32), comptés dans la portée du tenant (RLS forcée). */
@Component
public class DenombrementSitesAdaptateur implements DenombrementSites {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public DenombrementSitesAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public long actifsLe(LocataireId locataire, LocalDate jour) {
        portee.appliquer(locataire);
        return jdbc.sql(OrganisationSql.NOMBRE_SITES_ACTIFS).param("locataire", locataire.valeur()).param("jour", jour)
                .query(Long.class).single();
    }
}
