package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.PertesStockPubliees;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PerteStockPublieeVue;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implémente le port publié : le stock qui précède chaque mouvement est la somme glissante des mouvements antérieurs de la même
 * denrée au site (ordre de survenue, puis identifiant) ; une perte de la période qui le dépasse est rendue. Requête au texte fixe et
 * paramétrée ; la RLS isole le tenant, la requête le filtre aussi.
 */
@Component
public class PertesStockPublieesAdaptateur implements PertesStockPubliees {

    static final String PERTES = "SELECT site_id, id, denree_id, survenu_le, -quantite AS perdue, stock_avant FROM ("
            + "SELECT site_id, id, denree_id, nature, quantite, survenu_le, COALESCE(SUM(quantite) OVER (PARTITION BY site_id, denree_id "
            + "ORDER BY survenu_le, id ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING), 0) AS stock_avant "
            + "FROM inventaire.mouvement WHERE locataire_id = :locataire AND site_id IN (:sites) AND survenu_le < :jusqua) m "
            + "WHERE nature = 'PERTE' AND survenu_le >= :depuis AND -quantite > stock_avant "
            + "ORDER BY site_id, survenu_le, id LIMIT :limite";

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public PertesStockPublieesAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    /** Perte lue et son site. */
    private record Lue(UUID site, PerteStockPublieeVue perte) {
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; cumul des mouvements de chaque denrée jusqu'à la fin de la période ; ≤ 20 000 pertes")
    public Map<UUID, List<PerteStockPublieeVue>> pertesSuperieuresAuStock(LocataireId locataire, Demande demande) {
        if (demande.sites().isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        List<Lue> lues = jdbc.sql(PERTES).param("locataire", locataire.valeur()).param("sites", demande.sites())
                .param("depuis", Timestamp.from(demande.depuis())).param("jusqua", Timestamp.from(demande.jusqua()))
                .param("limite", PERTES_MAX + 1).query((ligne, rang) -> lue(ligne)).list();
        if (lues.size() > PERTES_MAX) {
            throw new IllegalArgumentException("au plus " + PERTES_MAX + " pertes par lecture");
        }
        return lues.stream().collect(Collectors.groupingBy(Lue::site, LinkedHashMap::new, Collectors.mapping(Lue::perte,
                Collectors.toList())));
    }

    private static Lue lue(ResultSet ligne) throws SQLException {
        return new Lue(ligne.getObject("site_id", UUID.class), new PerteStockPublieeVue(ligne.getObject("id", UUID.class),
                ligne.getObject("denree_id", UUID.class), ligne.getTimestamp("survenu_le").toInstant(), ligne.getBigDecimal("perdue"),
                ligne.getBigDecimal("stock_avant")));
    }
}
