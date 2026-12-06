package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Lectures multi-sites (VF-34b, ADR 0163) : les lignes d'une seule requête, regroupées par site dans l'ordre où la base les rend ;
 * les sites demandés passent en paramètre de liste, jamais dans le texte.
 */
public final class LignesParSiteMappeur {

    private LignesParSiteMappeur() {
    }

    public static List<UUID> identifiants(Set<SiteId> sites) {
        return sites.stream().map(SiteId::valeur).toList();
    }

    public static SiteId site(ResultSet ligne) throws SQLException {
        return new SiteId(ligne.getObject("site_id", UUID.class));
    }

    public static <T> Map<SiteId, List<T>> regrouper(List<Map.Entry<SiteId, T>> lignes) {
        return lignes.stream().collect(Collectors.groupingBy(Map.Entry::getKey, LinkedHashMap::new,
                Collectors.mapping(Map.Entry::getValue, Collectors.toList())));
    }
}
