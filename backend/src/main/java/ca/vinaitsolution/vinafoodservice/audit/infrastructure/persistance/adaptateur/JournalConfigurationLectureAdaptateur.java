package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresJournal;
import ca.vinaitsolution.vinafoodservice.audit.application.port.JournalConfigurationLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.EntreeJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.mappeur.AuditPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.sql.JournalConfigurationSql;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Lectures du journal (MT-05) en SQL : filtres, versions d'un objet, chaîne par rang ; jours convertis au fuseau de l'horloge. */
@Repository
public class JournalConfigurationLectureAdaptateur implements JournalConfigurationLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final AuditPersistanceMappeur mappeur;
    private final Clock horloge;

    public JournalConfigurationLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee, AuditPersistanceMappeur mappeur, Clock horloge) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.mappeur = mappeur;
        this.horloge = horloge;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EntreeJournalVue> lister(LocataireId locataire, CriteresJournal criteres, Pagination pagination) {
        Map<String, Object> parametres = new HashMap<>(Map.of("locataire", locataire.valeur()));
        StringBuilder filtre = new StringBuilder(JournalConfigurationSql.SOURCE);
        criteres.famille().ifPresent(famille -> {
            filtre.append(JournalConfigurationSql.FAMILLE);
            parametres.put("famille", famille);
            parametres.put("prefixe", famille + ".");
        });
        criteres.objet().ifPresent(objet -> ajouter(filtre, JournalConfigurationSql.OBJET, parametres, Map.of("objet", objet)));
        criteres.acteur().ifPresent(acteur -> ajouter(filtre, JournalConfigurationSql.ACTEUR, parametres, Map.of("acteur", acteur)));
        criteres.debut().ifPresent(debut -> ajouter(filtre, JournalConfigurationSql.DEPUIS, parametres,
                Map.of("depuis", Timestamp.from(debut.atStartOfDay(horloge.getZone()).toInstant()))));
        criteres.fin().ifPresent(fin -> ajouter(filtre, JournalConfigurationSql.AVANT, parametres,
                Map.of("avant", Timestamp.from(fin.plusDays(1).atStartOfDay(horloge.getZone()).toInstant()))));
        return page(locataire, filtre.toString(), JournalConfigurationSql.PLUS_RECENTS, new Lot(parametres, pagination));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EntreeJournalVue> versions(LocataireId locataire, String famille, String objet, Pagination pagination) {
        return page(locataire, JournalConfigurationSql.SOURCE + JournalConfigurationSql.VERSIONS, JournalConfigurationSql.PAR_VERSION,
                new Lot(Map.of("locataire", locataire.valeur(), "famille", famille, "objet", objet), pagination));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EntreeJournalVue> version(LocataireId locataire, String famille, String objet, int version) {
        portee.appliquer(locataire);
        return jdbc.sql(JournalConfigurationSql.COLONNES + JournalConfigurationSql.SOURCE + JournalConfigurationSql.VERSION)
                .params(Map.of("locataire", locataire.valeur(), "famille", famille, "objet", objet, "version", version))
                .query(ligne()).optional();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EntreeJournalVue> chaine(LocataireId locataire, Pagination pagination) {
        return page(locataire, JournalConfigurationSql.SOURCE, JournalConfigurationSql.PAR_RANG,
                new Lot(Map.of("locataire", locataire.valeur()), pagination));
    }

    /** Paramètres du filtre et page demandée. */
    private record Lot(Map<String, Object> parametres, Pagination pagination) {
    }

    private Page<EntreeJournalVue> page(LocataireId locataire, String filtre, String ordre, Lot lot) {
        portee.appliquer(locataire);
        long total = jdbc.sql(JournalConfigurationSql.COMPTER + filtre).params(lot.parametres()).query(Long.class).single();
        Map<String, Object> parametres = new HashMap<>(lot.parametres());
        parametres.put("taille", lot.pagination().taille());
        parametres.put("decalage", lot.pagination().decalage());
        return new Page<>(jdbc.sql(JournalConfigurationSql.COLONNES + filtre + ordre).params(parametres).query(ligne()).list(),
                lot.pagination().page(), lot.pagination().taille(), total);
    }

    private static void ajouter(StringBuilder filtre, String fragment, Map<String, Object> parametres, Map<String, Object> valeurs) {
        filtre.append(fragment);
        parametres.putAll(valeurs);
    }

    private RowMapper<EntreeJournalVue> ligne() {
        return (ligne, rang) -> new EntreeJournalVue(ligne.getLong("rang"), ligne.getTimestamp("horodatage").toInstant(),
                ligne.getString("acteur"), ligne.getString("domaine"), ligne.getString("objet"), ligne.getInt("version"),
                mappeur.contenu(ligne.getString("contenu")), new EntreeJournalVue.Chainage(ligne.getString("empreinte_precedente"),
                ligne.getString("empreinte")));
    }
}
