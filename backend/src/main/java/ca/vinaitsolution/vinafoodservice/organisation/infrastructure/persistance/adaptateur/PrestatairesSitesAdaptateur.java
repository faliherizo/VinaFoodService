package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PrestatairesSites;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.AffectationPrestataireVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PrestataireSiteVue;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.sql.PrestatairesSitesSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Prestataires des sites à un jour, sous la portée RLS du tenant ; au plus un par site, 200 sites au plus. Affectations datées d'un
 * intervalle (VF-45), 200 au plus.
 */
@Repository
public class PrestatairesSitesAdaptateur implements PrestatairesSites {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public PrestatairesSitesAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<PrestataireSiteVue> prestataires(LocataireId locataire, LocalDate jour) {
        portee.appliquer(locataire);
        return jdbc.sql(PrestatairesSitesSql.PRESTATAIRES).param("locataire", locataire.valeur()).param("jour", jour)
                .param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> new PrestataireSiteVue(ligne.getObject(1, UUID.class), ligne.getObject(2, UUID.class),
                        ligne.getString(3))).list();
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<AffectationPrestataireVue> affectations(LocataireId locataire, LocalDate du, LocalDate au) {
        portee.appliquer(locataire);
        return jdbc.sql(PrestatairesSitesSql.AFFECTATIONS).param("locataire", locataire.valeur()).param("du", du).param("au", au)
                .param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> new AffectationPrestataireVue(ligne.getObject(1, UUID.class), ligne.getObject(2, UUID.class),
                        ligne.getString(3), ligne.getObject(4, LocalDate.class), Optional.ofNullable(ligne.getObject(5, LocalDate.class))))
                .list();
    }
}
