package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Tout ce que le calcul des besoins lit, chargé une fois (EF-36) : la période, les menus approuvés de ses jours, les présences
 * prévues par repas, les compositions des recettes servies, les denrées et leurs conversions, puis les soldes à retrancher.
 */
public record SourcesBesoins(PeriodeBesoins periode, List<MenuDuJour> menus, Map<RepasDate, Integer> presences, Recettes recettes,
                             Soldes soldes) {

    /** Compositions des recettes servies et denrées qu'elles emploient. */
    public record Recettes(Map<RecetteId, CompositionRecette> compositions, Map<DenreeId, ConversionsDenree> denrees) {

        public Recettes {
            compositions = Map.copyOf(compositions);
            denrees = Map.copyOf(denrees);
        }
    }

    public SourcesBesoins {
        Objects.requireNonNull(periode, "periode");
        menus = List.copyOf(menus);
        presences = Map.copyOf(presences);
        Objects.requireNonNull(recettes, "recettes");
        Objects.requireNonNull(soldes, "soldes");
    }
}
