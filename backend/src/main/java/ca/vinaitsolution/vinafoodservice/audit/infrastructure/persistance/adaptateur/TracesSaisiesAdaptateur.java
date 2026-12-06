package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresSaisies;
import ca.vinaitsolution.vinafoodservice.audit.application.port.TracesSaisiesLecture;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.TracesSaisiesRepository;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TraceSaisie;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.mappeur.AuditPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.sql.TracesSaisiesSql;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Journal des saisies (EF-62, ADR 0156) en SQL : ajout seul (SELECT, INSERT accordés), lecture filtrée et paginée ; jours convertis
 * au fuseau de l'horloge. Une portée vide ne lit rien.
 */
@Repository
public class TracesSaisiesAdaptateur implements TracesSaisiesRepository, TracesSaisiesLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final Outils outils;

    /** Conversion du contenu JSON et fuseau des jours. */
    public record Outils(JsonMapper json, AuditPersistanceMappeur mappeur, Clock horloge) {
    }

    public TracesSaisiesAdaptateur(JdbcClient jdbc, PorteeLocataire portee, Outils outils) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.outils = outils;
    }

    @Override
    @Transactional
    public void ajouter(LocataireId locataire, TraceSaisie trace) {
        portee.appliquer(locataire);
        Map<String, Object> valeurs = new HashMap<>();
        valeurs.put("locataire", locataire.valeur());
        valeurs.put("id", trace.id());
        valeurs.put("nature", trace.nature());
        valeurs.put("objet", trace.repere().objet());
        valeurs.put("site", trace.repere().site().orElse(null));
        valeurs.put("jour", trace.repere().jour().map(Date::valueOf).orElse(null));
        valeurs.put("valeur", trace.valeur().orElse(null));
        valeurs.put("contenu", outils.json().writeValueAsString(trace.contenu()));
        valeurs.put("auteur", trace.signature().auteur().sujet());
        valeurs.put("le", Timestamp.from(trace.signature().le()));
        jdbc.sql(TracesSaisiesSql.INSERTION).params(valeurs).update();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TraceSaisie> lister(LocataireId locataire, CriteresSaisies criteres, Pagination pagination) {
        if (criteres.portee().filter(Set::isEmpty).isPresent()) {
            return new Page<>(List.of(), pagination.page(), pagination.taille(), 0);
        }
        Map<String, Object> parametres = new HashMap<>(Map.of("locataire", locataire.valeur()));
        StringBuilder filtre = new StringBuilder(TracesSaisiesSql.SOURCE);
        criteres.nature().ifPresent(nature -> ajouter(filtre, TracesSaisiesSql.NATURE, parametres, Map.of("nature", nature)));
        criteres.site().ifPresent(site -> ajouter(filtre, TracesSaisiesSql.SITE, parametres, Map.of("site", site)));
        criteres.objet().ifPresent(objet -> ajouter(filtre, TracesSaisiesSql.OBJET, parametres, Map.of("objet", objet)));
        criteres.debut().ifPresent(debut -> ajouter(filtre, TracesSaisiesSql.DEPUIS, parametres, Map.of("depuis", debutDu(debut))));
        criteres.fin().ifPresent(fin -> ajouter(filtre, TracesSaisiesSql.AVANT, parametres, Map.of("avant", debutDu(fin.plusDays(1)))));
        criteres.portee().ifPresent(sites -> ajouter(filtre, TracesSaisiesSql.PORTEE, parametres, Map.of("sites", List.copyOf(sites))));
        portee.appliquer(locataire);
        long total = jdbc.sql(TracesSaisiesSql.COMPTER + filtre).params(parametres).query(Long.class).single();
        parametres.put("taille", pagination.taille());
        parametres.put("decalage", pagination.decalage());
        return new Page<>(jdbc.sql(TracesSaisiesSql.COLONNES + filtre + TracesSaisiesSql.PLUS_RECENTES).params(parametres)
                .query(ligne()).list(), pagination.page(), pagination.taille(), total);
    }

    private Timestamp debutDu(LocalDate jour) {
        return Timestamp.from(jour.atStartOfDay(outils.horloge().getZone()).toInstant());
    }

    private static void ajouter(StringBuilder filtre, String fragment, Map<String, Object> parametres, Map<String, Object> valeurs) {
        filtre.append(fragment);
        parametres.putAll(valeurs);
    }

    /** Ligne de {@code audit.trace_saisie} vers la trace du domaine (aussi lue par la publication aux autres modules). */
    public RowMapper<TraceSaisie> ligne() {
        return (ligne, rang) -> new TraceSaisie(ligne.getObject("id", UUID.class), ligne.getString("nature"),
                new TraceSaisie.Repere(ligne.getString("objet"), Optional.ofNullable(ligne.getObject("site_id", UUID.class)),
                        Optional.ofNullable(ligne.getDate("jour")).map(Date::toLocalDate)),
                Optional.ofNullable(ligne.getBigDecimal("valeur")), outils.mappeur().contenu(ligne.getString("contenu")),
                new TraceSaisie.Signature(new Acteur(ligne.getString("auteur")), ligne.getTimestamp("saisie_le").toInstant()));
    }
}
