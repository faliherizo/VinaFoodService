package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresConsultations;
import ca.vinaitsolution.vinafoodservice.audit.application.port.ConsultationLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.ConsultationVue;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.sql.ConsultationSensibleSql;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Journal des consultations sensibles (MT-09 c) en SQL, sous la RLS du tenant ; jours convertis au fuseau de l'horloge. */
@Repository
public class ConsultationLectureAdaptateur implements ConsultationLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final Clock horloge;

    public ConsultationLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee, Clock horloge) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.horloge = horloge;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ConsultationVue> lister(LocataireId locataire, CriteresConsultations criteres, Pagination pagination) {
        portee.appliquer(locataire);
        Map<String, Object> parametres = new HashMap<>(Map.of("locataire", locataire.valeur()));
        StringBuilder filtre = new StringBuilder(ConsultationSensibleSql.SOURCE);
        criteres.acteur().ifPresent(acteur -> ajouter(filtre, ConsultationSensibleSql.ACTEUR, parametres, Map.of("acteur", acteur)));
        criteres.debut().ifPresent(debut -> ajouter(filtre, ConsultationSensibleSql.DEPUIS, parametres,
                Map.of("depuis", Timestamp.from(debut.atStartOfDay(horloge.getZone()).toInstant()))));
        criteres.fin().ifPresent(fin -> ajouter(filtre, ConsultationSensibleSql.AVANT, parametres,
                Map.of("avant", Timestamp.from(fin.plusDays(1).atStartOfDay(horloge.getZone()).toInstant()))));
        long total = jdbc.sql(ConsultationSensibleSql.COMPTER + filtre).params(parametres).query(Long.class).single();
        parametres.put("taille", pagination.taille());
        parametres.put("decalage", pagination.decalage());
        return new Page<>(jdbc.sql(ConsultationSensibleSql.COLONNES + filtre + ConsultationSensibleSql.PLUS_RECENTES).params(parametres)
                .query((ligne, rang) -> vue(ligne)).list(), pagination.page(), pagination.taille(), total);
    }

    private static void ajouter(StringBuilder filtre, String fragment, Map<String, Object> parametres, Map<String, Object> valeurs) {
        filtre.append(fragment);
        parametres.putAll(valeurs);
    }

    private static ConsultationVue vue(ResultSet ligne) throws SQLException {
        return new ConsultationVue(ligne.getObject("id", UUID.class), ligne.getString("acteur"), ligne.getString("nature"),
                ligne.getObject("personne_id", UUID.class), ligne.getObject("element_id", UUID.class), Optional.ofNullable(ligne.getString("motif")),
                ligne.getObject("horodatage", OffsetDateTime.class).toInstant());
    }
}
