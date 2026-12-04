package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.AffectationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur.PartenaireLigneMappeur;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.sql.PartenaireSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Projections des partenaires et de leurs affectations, sous la portée RLS du tenant. */
@Repository
public class PartenaireLectureAdaptateur implements PartenaireLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public PartenaireLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PartenaireVue> partenaires(LocataireId locataire) {
        portee.appliquer(locataire);
        return jdbc.sql(PartenaireSql.PARTENAIRES).param("locataire", locataire.valeur()).param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> PartenaireLigneMappeur.vue(ligne)).list();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PartenaireVue> partenaire(LocataireId locataire, PartenaireId partenaire) {
        portee.appliquer(locataire);
        return jdbc.sql(PartenaireSql.PARTENAIRE).param("locataire", locataire.valeur()).param("id", partenaire.valeur())
                .query((ligne, rang) -> PartenaireLigneMappeur.vue(ligne)).optional();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AffectationVue> affectations(LocataireId locataire, PartenaireId partenaire, LocalDate aujourdhui) {
        portee.appliquer(locataire);
        return jdbc.sql(PartenaireSql.AFFECTATIONS).param("locataire", locataire.valeur()).param("partenaire", partenaire.valeur())
                .param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> PartenaireLigneMappeur.affectationVue(ligne, aujourdhui)).list();
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> sitesDesservis(LocataireId locataire, PartenaireId partenaire, LocalDate aujourdhui) {
        portee.appliquer(locataire);
        return Set.copyOf(jdbc.sql(PartenaireSql.SITES_DESSERVIS).param("locataire", locataire.valeur())
                .param("partenaire", partenaire.valeur()).param("jour", aujourdhui).param("limite", ReferentielBorne.MAXIMUM)
                .query(UUID.class).list());
    }
}
