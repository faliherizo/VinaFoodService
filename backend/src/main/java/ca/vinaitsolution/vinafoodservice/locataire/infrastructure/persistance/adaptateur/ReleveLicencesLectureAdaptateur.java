package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ReleveLicencesLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReleveLicencesVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.IntervalleReleves;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur.ReleveLicencesLigneMappeur;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.sql.LicencesSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Lecture filtrée et paginée des relevés (ADR 0114), dans la portée du tenant lu : la RLS du tenant filtre chaque ligne. */
@Repository
public class ReleveLicencesLectureAdaptateur implements ReleveLicencesLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public ReleveLicencesLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReleveLicencesVue> releves(LocataireId locataire, IntervalleReleves intervalle, Pagination pagination) {
        portee.appliquer(locataire);
        List<ReleveLicencesVue> elements = filtre(LicencesSql.RELEVES, locataire, intervalle).param("limite", pagination.taille())
                .param("decalage", pagination.decalage()).query((ligne, rang) -> ReleveLicencesLigneMappeur.vue(ligne)).list();
        long total = filtre(LicencesSql.NOMBRE_RELEVES, locataire, intervalle).query(Long.class).single();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    private JdbcClient.StatementSpec filtre(String sql, LocataireId locataire, IntervalleReleves intervalle) {
        return jdbc.sql(sql).param("locataire", locataire.valeur()).param("du", intervalle.du().orElse(null))
                .param("au", intervalle.au().orElse(null));
    }
}
