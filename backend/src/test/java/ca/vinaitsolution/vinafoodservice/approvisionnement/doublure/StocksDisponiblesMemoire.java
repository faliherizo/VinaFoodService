package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StocksDisponibles;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Stock théorique en mémoire (somme des mouvements par tenant, site et denrée), compté pour zéro s'il est négatif. */
public final class StocksDisponiblesMemoire implements StocksDisponibles {

    private final Map<List<Object>, BigDecimal> theoriques = new HashMap<>();

    public void mouvoir(LocataireId locataire, SiteId site, DenreeId denree, BigDecimal quantite) {
        theoriques.merge(List.of(locataire, site, denree), quantite, BigDecimal::add);
    }

    @Override
    public boolean estTenu() {
        return true;
    }

    @Override
    public Map<DenreeId, BigDecimal> disponibles(LocataireId locataire, SiteId site, Set<DenreeId> denrees) {
        Map<DenreeId, BigDecimal> disponibles = new HashMap<>();
        denrees.forEach(denree -> {
            BigDecimal theorique = theoriques.get(List.of(locataire, site, denree));
            if (theorique != null) {
                disponibles.put(denree, theorique.max(BigDecimal.ZERO));
            }
        });
        return disponibles;
    }
}
