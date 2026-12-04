package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.InstallationLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.LieuStockageVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.RegionVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur.OrganisationLigneMappeur;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.sql.OrganisationSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class InstallationLectureAdaptateur implements InstallationLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public InstallationLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<InstallationVue> lister(LocataireId locataire, LocalDate aujourdhui) {
        portee.appliquer(locataire);
        return jdbc.sql(OrganisationSql.LISTE).param("locataire", locataire.valeur()).param("jour", aujourdhui)
                .param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> OrganisationLigneMappeur.vue(ligne)).list();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<InstallationVue> parIdentifiant(LocataireId locataire, InstallationId id, LocalDate aujourdhui) {
        portee.appliquer(locataire);
        return jdbc.sql(OrganisationSql.VUE_PAR_IDENTIFIANT).param("locataire", locataire.valeur())
                .param("jour", aujourdhui).param("id", id.valeur())
                .query((ligne, rang) -> OrganisationLigneMappeur.vue(ligne)).optional();
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<LieuStockageVue> lieuxStockage(LocataireId locataire, InstallationId installation) {
        portee.appliquer(locataire);
        return jdbc.sql(OrganisationSql.LIEUX_STOCKAGE).param("locataire", locataire.valeur())
                .param("installation", installation.valeur()).param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> OrganisationLigneMappeur.lieuStockage(ligne)).list();
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<RegionVue> regions(LocataireId locataire) {
        portee.appliquer(locataire);
        return jdbc.sql(OrganisationSql.REGIONS).param("locataire", locataire.valeur()).param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> OrganisationLigneMappeur.region(ligne)).list();
    }
}
