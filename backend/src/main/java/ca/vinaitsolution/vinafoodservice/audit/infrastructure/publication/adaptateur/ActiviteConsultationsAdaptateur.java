package ca.vinaitsolution.vinafoodservice.audit.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.port.ActiviteConsultations;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.ActiviteActeurVue;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.sql.ConsultationSensibleSql;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;

/** Activité d'un acteur lue au journal des consultations (ST-12 a), sous la RLS du tenant ; se joint à la transaction appelante. */
@Component
public class ActiviteConsultationsAdaptateur implements ActiviteConsultations {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public ActiviteConsultationsAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public ActiviteActeurVue activite(LocataireId locataire, String acteur, String nature, Instant depuis) {
        portee.appliquer(locataire);
        return jdbc.sql(ConsultationSensibleSql.ACTIVITE).params(Map.of("locataire", locataire.valeur(), "acteur", acteur, "nature", nature,
                "depuis", Timestamp.from(depuis))).query((ligne, rang) -> new ActiviteActeurVue(ligne.getLong("consultations"),
                ligne.getLong("personnes"), Optional.ofNullable(ligne.getObject("premiere", OffsetDateTime.class)).map(OffsetDateTime::toInstant)))
                .single();
    }
}
