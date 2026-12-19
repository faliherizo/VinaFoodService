package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ArticlesRecusPublies;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ArticleRecuPublieVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implémente le port publié : une requête au texte fixe et paramétrée joint la réception attestée, sa commande, ses lignes et la
 * somme de leurs constats ; la RLS isole le tenant, la requête le filtre aussi.
 */
@Component
public class ArticlesRecusPubliesAdaptateur implements ArticlesRecusPublies {

    static final String ARTICLES = "SELECT c.site_id, c.id, c.numero, r.livree_le, l.denree_id, l.denree_nom, l.commandee, l.prix, "
            + "SUM(k.quantite_livree) AS livree, BOOL_OR(k.substitution IS NOT NULL) AS substituee, MAX(k.prix_substitution) AS prix_recu "
            + "FROM approvisionnement.reception r JOIN approvisionnement.commande c ON c.locataire_id = r.locataire_id "
            + "AND c.id = r.commande_id JOIN approvisionnement.ligne_commande l ON l.locataire_id = c.locataire_id "
            + "AND l.commande_id = c.id JOIN approvisionnement.constat_reception k ON k.locataire_id = r.locataire_id "
            + "AND k.reception_id = r.id AND k.denree_id = l.denree_id "
            + "WHERE r.locataire_id = :locataire AND r.etat = 'ATTESTEE' AND c.site_id IN (:sites) AND r.livree_le BETWEEN :du AND :au "
            + "GROUP BY c.site_id, c.id, c.numero, r.livree_le, l.denree_id, l.denree_nom, l.commandee, l.prix "
            + "ORDER BY c.site_id, r.livree_le, c.numero, l.denree_id LIMIT :limite";

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public ArticlesRecusPubliesAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    /** Article lu et son site. */
    private record Lu(UUID site, ArticleRecuPublieVue article) {
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 31 jours ; ≤ 60 000 articles reçus")
    public Map<UUID, List<ArticleRecuPublieVue>> articles(LocataireId locataire, Demande demande) {
        if (demande.sites().isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        List<Lu> lus = jdbc.sql(ARTICLES).param("locataire", locataire.valeur()).param("sites", demande.sites())
                .param("du", demande.du()).param("au", demande.au()).param("limite", ARTICLES_MAX + 1)
                .query((ligne, rang) -> lu(ligne)).list();
        if (lus.size() > ARTICLES_MAX) {
            throw new IllegalArgumentException("au plus " + ARTICLES_MAX + " articles reçus par lecture");
        }
        return lus.stream().collect(Collectors.groupingBy(Lu::site, LinkedHashMap::new, Collectors.mapping(Lu::article,
                Collectors.toList())));
    }

    private static Lu lu(ResultSet ligne) throws SQLException {
        return new Lu(ligne.getObject("site_id", UUID.class), new ArticleRecuPublieVue(
                new ArticleRecuPublieVue.Commande(ligne.getObject("id", UUID.class), ligne.getString("numero"),
                        ligne.getObject("livree_le", LocalDate.class)),
                new ArticleRecuPublieVue.Denree(ligne.getObject("denree_id", UUID.class), ligne.getString("denree_nom")),
                new ArticleRecuPublieVue.Quantites(ligne.getBigDecimal("commandee"), ligne.getBigDecimal("livree")),
                new ArticleRecuPublieVue.Prix(ligne.getBigDecimal("prix"), Optional.ofNullable(ligne.getBigDecimal("prix_recu")),
                        ligne.getBoolean("substituee"))));
    }
}
