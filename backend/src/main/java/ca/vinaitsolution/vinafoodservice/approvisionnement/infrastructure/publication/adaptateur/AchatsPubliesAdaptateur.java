package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.AchatsPublies;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.AchatPublieVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/**
 * Implémente le port publié : une requête au texte fixe et paramétrée joint la réception attestée, sa commande, ses lignes et le
 * dernier constat de chaque article (rang le plus élevé), puis agrège les montants gardés. La RLS isole le tenant, la requête le
 * filtre aussi.
 */
@Component
public class AchatsPubliesAdaptateur implements AchatsPublies {

    static final String ACHATS = "SELECT c.site_id, c.fournisseur_id, l.denree_id, MAX(l.denree_nom) AS nom, "
            + "SUM(k.gardee * COALESCE(k.prix_substitution, l.prix)) AS montant "
            + "FROM approvisionnement.reception r JOIN approvisionnement.commande c ON c.locataire_id = r.locataire_id "
            + "AND c.id = r.commande_id JOIN approvisionnement.ligne_commande l ON l.locataire_id = c.locataire_id "
            + "AND l.commande_id = c.id JOIN LATERAL (SELECT d.quantite_livree - d.quantite_retournee AS gardee, d.prix_substitution "
            + "FROM approvisionnement.constat_reception d WHERE d.locataire_id = r.locataire_id AND d.reception_id = r.id "
            + "AND d.denree_id = l.denree_id ORDER BY d.rang DESC LIMIT 1) k ON TRUE "
            + "WHERE r.locataire_id = :locataire AND r.etat = 'ATTESTEE' AND c.site_id IN (:sites) AND r.livree_le BETWEEN :du AND :au "
            + "GROUP BY c.site_id, c.fournisseur_id, l.denree_id "
            + "ORDER BY c.site_id, c.fournisseur_id, l.denree_id LIMIT :limite";

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public AchatsPubliesAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée ; ≤ 20 000 agrégats (site, fournisseur, denrée) + 1")
    public List<AchatPublieVue> achats(LocataireId locataire, Demande demande) {
        if (demande.sites().isEmpty() || demande.au().isBefore(demande.du())) {
            return List.of();
        }
        portee.appliquer(locataire);
        return jdbc.sql(ACHATS).param("locataire", locataire.valeur()).param("sites", demande.sites())
                .param("du", demande.du()).param("au", demande.au()).param("limite", ACHATS_MAX + 1)
                .query((ligne, rang) -> achat(ligne)).list();
    }

    private static AchatPublieVue achat(ResultSet ligne) throws SQLException {
        return new AchatPublieVue(ligne.getObject("site_id", UUID.class), ligne.getObject("fournisseur_id", UUID.class),
                ligne.getObject("denree_id", UUID.class), ligne.getString("nom"), ligne.getBigDecimal("montant"));
    }
}
