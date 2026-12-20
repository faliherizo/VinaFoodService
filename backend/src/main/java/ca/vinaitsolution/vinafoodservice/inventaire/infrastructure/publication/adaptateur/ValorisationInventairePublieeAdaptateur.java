package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ValorisationInventairePubliee;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Implémente le port publié : deux requêtes au texte fixe et paramétrées sur le journal des mouvements, agrégées par site. La
 * consommation retient les natures {@code SORTIE_PRODUCTION} et {@code PERTE} (ADR 0179) : une sortie pour le service traiteur,
 * un transfert ou un ajustement de compte n'est pas une denrée consommée par les convives du site. La RLS isole le tenant, la
 * requête le filtre aussi.
 */
@Component
public class ValorisationInventairePublieeAdaptateur implements ValorisationInventairePubliee {

    static final String VALEURS = "SELECT site_id, SUM(valeur) AS montant FROM inventaire.mouvement "
            + "WHERE locataire_id = :locataire AND site_id IN (:sites) AND survenu_le < :jusqua GROUP BY site_id ORDER BY site_id";
    static final String CONSOMMATIONS = "SELECT site_id, -SUM(valeur) AS montant FROM inventaire.mouvement "
            + "WHERE locataire_id = :locataire AND site_id IN (:sites) AND nature IN ('SORTIE_PRODUCTION', 'PERTE') "
            + "AND survenu_le >= :depuis AND survenu_le < :jusqua GROUP BY site_id ORDER BY site_id";

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public ValorisationInventairePublieeAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    public Map<UUID, BigDecimal> valeurs(LocataireId locataire, Set<UUID> sites, Instant jusqua) {
        if (borner(sites)) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return lire(jdbc.sql(VALEURS).param("locataire", locataire.valeur()).param("sites", sites)
                .param("jusqua", Timestamp.from(jusqua)));
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    public Map<UUID, BigDecimal> consommations(LocataireId locataire, Fenetre fenetre) {
        if (borner(fenetre.sites()) || !fenetre.depuis().isBefore(fenetre.jusqua())) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return lire(jdbc.sql(CONSOMMATIONS).param("locataire", locataire.valeur()).param("sites", fenetre.sites())
                .param("depuis", Timestamp.from(fenetre.depuis())).param("jusqua", Timestamp.from(fenetre.jusqua())));
    }

    /** Vrai si rien n'est à lire ; au-delà de la borne, refus (jamais une lecture tronquée). */
    private static boolean borner(Set<UUID> sites) {
        if (sites.size() > SITES_MAX) {
            throw new IllegalArgumentException("au plus " + SITES_MAX + " sites par lecture de la valorisation");
        }
        return sites.isEmpty();
    }

    private static Map<UUID, BigDecimal> lire(JdbcClient.StatementSpec requete) {
        Map<UUID, BigDecimal> parSite = new LinkedHashMap<>();
        requete.query((ligne, rang) -> Map.entry(ligne.getObject("site_id", UUID.class), ligne.getBigDecimal("montant"))).list()
                .forEach(entree -> parSite.put(entree.getKey(), entree.getValue()));
        return parSite;
    }
}
