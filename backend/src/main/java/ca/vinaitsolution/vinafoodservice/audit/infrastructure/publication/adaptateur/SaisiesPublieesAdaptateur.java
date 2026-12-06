package ca.vinaitsolution.vinafoodservice.audit.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.port.SaisiesPubliees;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.SaisiePublieeVue;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TraceSaisie;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.adaptateur.TracesSaisiesAdaptateur;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.sql.TracesSaisiesSql;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/** Saisies tracées de plusieurs sites, publiées aux autres modules en une requête (VF-31, VF-34b, EF-62) ; un site mal formé ne rend rien. */
@Component
public class SaisiesPublieesAdaptateur implements SaisiesPubliees {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final TracesSaisiesAdaptateur traces;

    public SaisiesPublieesAdaptateur(JdbcClient jdbc, PorteeLocataire portee, TracesSaisiesAdaptateur traces) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.traces = traces;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 5 000 saisies")
    public Map<String, List<SaisiePublieeVue>> saisies(LocataireId locataire, Fenetre fenetre) {
        List<UUID> sites = fenetre.sites().stream().flatMap(site -> site(site).stream()).toList();
        if (sites.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        Map<String, List<SaisiePublieeVue>> parSite = jdbc.sql(TracesSaisiesSql.PUBLIEES).param("locataire", locataire.valeur())
                .param("sites", sites).param("depuis", Timestamp.from(fenetre.depuis())).param("avant", Timestamp.from(fenetre.jusqua()))
                .param("limite", SAISIES_MAX * sites.size() + 1).query(traces.ligne()).list().stream()
                .collect(Collectors.groupingBy(trace -> trace.repere().site().orElseThrow().toString(), LinkedHashMap::new,
                        Collectors.mapping(SaisiesPublieesAdaptateur::vue, Collectors.toList())));
        if (parSite.values().stream().anyMatch(saisies -> saisies.size() > SAISIES_MAX)) {
            throw new IllegalArgumentException("au plus " + SAISIES_MAX + " saisies par site et par lecture");
        }
        return parSite;
    }

    private static SaisiePublieeVue vue(TraceSaisie trace) {
        return new SaisiePublieeVue(trace.nature(), trace.repere().objet(), trace.repere().jour(), trace.valeur(),
                trace.signature().auteur(), trace.signature().le());
    }

    private static Optional<UUID> site(String texte) {
        try {
            return Optional.of(UUID.fromString(texte));
        } catch (IllegalArgumentException malForme) {
            return Optional.empty();
        }
    }
}
