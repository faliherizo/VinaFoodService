package ca.vinaitsolution.vinafoodservice.production.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.production.application.port.BilansMetsPublies;
import ca.vinaitsolution.vinafoodservice.production.application.vue.BilanMetsPublieVue;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implémente le port publié : une requête SQL au texte fixe et paramétrée lit, pour chaque mets produit, ses portions produites et
 * servies, la somme de ses surplus et celle de ses pertes en vigueur (une perte corrigée est remplacée par sa correction) ; la RLS
 * isole le tenant, la requête le filtre aussi.
 */
@Component
public class BilansMetsPubliesAdaptateur implements BilansMetsPublies {

    static final String BILANS = "SELECT p.site_id, p.jour, p.type_repas_id, p.recette_id, p.nom_mets, p.produite, "
            + "COALESCE(p.servie, 0) AS servie, "
            + "COALESCE((SELECT SUM(s.portions) FROM production.surplus s WHERE s.locataire_id = p.locataire_id "
            + "AND s.site_id = p.site_id AND s.jour = p.jour AND s.type_repas_id = p.type_repas_id AND s.recette_id = p.recette_id), 0) "
            + "AS surplus, "
            + "COALESCE((SELECT SUM(x.quantite) FROM production.perte x WHERE x.locataire_id = p.locataire_id AND x.site_id = p.site_id "
            + "AND x.jour = p.jour AND x.type_repas_id = p.type_repas_id AND x.objet_nature = 'METS' AND x.objet_id = p.recette_id "
            + "AND NOT EXISTS (SELECT 1 FROM production.perte c WHERE c.locataire_id = x.locataire_id AND c.corrige_id = x.id)), 0) "
            + "AS perdues "
            + "FROM production.production p WHERE p.locataire_id = :locataire AND p.site_id IN (:sites) "
            + "AND p.jour BETWEEN :du AND :au AND p.produite IS NOT NULL "
            + "ORDER BY p.site_id, p.jour, p.type_repas_id, p.recette_id LIMIT :limite";

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public BilansMetsPubliesAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    /** Bilan lu et son site. */
    private record Lu(UUID site, BilanMetsPublieVue bilan) {
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 31 jours ; ≤ 200 000 bilans de mets")
    public Map<UUID, List<BilanMetsPublieVue>> bilans(LocataireId locataire, Demande demande) {
        if (demande.sites().isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        List<Lu> lus = jdbc.sql(BILANS).param("locataire", locataire.valeur()).param("sites", demande.sites())
                .param("du", demande.du()).param("au", demande.au()).param("limite", LIGNES_MAX + 1)
                .query((ligne, rang) -> lu(ligne)).list();
        if (lus.size() > LIGNES_MAX) {
            throw new IllegalArgumentException("au plus " + LIGNES_MAX + " bilans de mets par lecture");
        }
        return lus.stream().collect(Collectors.groupingBy(Lu::site, LinkedHashMap::new, Collectors.mapping(Lu::bilan, Collectors.toList())));
    }

    private static Lu lu(ResultSet ligne) throws SQLException {
        return new Lu(ligne.getObject("site_id", UUID.class), new BilanMetsPublieVue(ligne.getObject("jour", LocalDate.class),
                ligne.getObject("type_repas_id", UUID.class), ligne.getObject("recette_id", UUID.class), ligne.getString("nom_mets"),
                new BilanMetsPublieVue.Portions(ligne.getBigDecimal("produite"), ligne.getBigDecimal("servie"),
                        ligne.getBigDecimal("surplus"), ligne.getBigDecimal("perdues"))));
    }
}
