package ca.vinaitsolution.vinafoodservice.finance.domaine.service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Coût prévu d'une semaine pour un site (EF-52 ; ADR 0104, 0160) : pour chaque repas prévu, ses convives × le coût par convive du menu
 * approuvé servi ce jour-là. Un convive prend un plat de chaque type offert, réparti également entre les recettes de ce type (moyenne
 * de leurs coûts par portion) ; une recette sans type de plat compte comme un type à elle seule. Les lacunes sont publiées en
 * facteurs : repas prévus sans menu, menus sans prévision, recettes non chiffrées, coûts partiels.
 */
public final class CalculPrevisionnel {

    private static final int DECIMALES = 2;

    private CalculPrevisionnel() {
    }

    /** Convives prévus d'un repas un jour donné. */
    public record RepasPrevu(LocalDate jour, UUID typeRepas, int presences) {

        public RepasPrevu {
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(typeRepas, "typeRepas");
        }
    }

    /** Recettes offertes à un repas du menu approuvé servi ce jour-là. */
    public record MenuServi(LocalDate jour, UUID typeRepas, List<UUID> recettes) {

        public MenuServi {
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(typeRepas, "typeRepas");
            recettes = List.copyOf(recettes);
        }
    }

    /** Coût par portion d'une recette à la date des prix, son type de plat et s'il est partiel. */
    public record CoutRecette(Optional<UUID> typePlat, BigDecimal parPortion, boolean estPartiel) {

        public CoutRecette {
            Objects.requireNonNull(typePlat, "typePlat");
            Objects.requireNonNull(parPortion, "parPortion");
        }
    }

    /** Facteurs publiés du calcul d'une semaine. */
    public record Facteurs(int presences, int repasSansMenu, int repasSansPrevision, int recettesNonChiffrees, int coutsPartiels) {
    }

    /** Coût prévu d'une semaine, au cent, et ses facteurs. */
    public record Prevision(BigDecimal montant, Facteurs facteurs) {

        public Prevision {
            Objects.requireNonNull(montant, "montant");
            Objects.requireNonNull(facteurs, "facteurs");
        }
    }

    /** Repas prévus, menus servis et coûts des recettes (à la date des prix de la semaine) d'une semaine. */
    public record Sources(List<RepasPrevu> repas, List<MenuServi> menus, Map<UUID, CoutRecette> couts) {

        public Sources {
            repas = List.copyOf(repas);
            menus = List.copyOf(menus);
            couts = Map.copyOf(couts);
        }
    }

    public static Prevision calculer(Sources sources) {
        Map<Cle, MenuServi> menus = new LinkedHashMap<>();
        sources.menus().forEach(menu -> menus.put(new Cle(menu.jour(), menu.typeRepas()), menu));
        Cumul cumul = new Cumul(sources.couts());
        Set<Cle> prevus = new HashSet<>();
        for (RepasPrevu repas : sources.repas()) {
            Cle cle = new Cle(repas.jour(), repas.typeRepas());
            prevus.add(cle);
            cumul.repas(repas, Optional.ofNullable(menus.get(cle)));
        }
        int sansPrevision = (int) menus.keySet().stream().filter(cle -> !prevus.contains(cle)).count();
        return new Prevision(cumul.montant.setScale(DECIMALES, RoundingMode.HALF_UP), new Facteurs(cumul.presences, cumul.sansMenu,
                sansPrevision, cumul.nonChiffrees.size(), cumul.partielles.size()));
    }

    private record Cle(LocalDate jour, UUID typeRepas) {
    }

    /** Accumulation : montant, convives, repas sans menu, recettes non chiffrées ou partielles. */
    private static final class Cumul {

        private final Map<UUID, CoutRecette> couts;
        private BigDecimal montant = BigDecimal.ZERO;
        private int presences;
        private int sansMenu;
        private final Set<UUID> nonChiffrees = new HashSet<>();
        private final Set<UUID> partielles = new HashSet<>();

        private Cumul(Map<UUID, CoutRecette> couts) {
            this.couts = couts;
        }

        private void repas(RepasPrevu repas, Optional<MenuServi> menu) {
            presences += repas.presences();
            if (menu.isEmpty()) {
                sansMenu++;
                return;
            }
            montant = montant.add(BigDecimal.valueOf(repas.presences()).multiply(parConvive(menu.get())));
        }

        private BigDecimal parConvive(MenuServi menu) {
            Map<UUID, BigDecimal[]> parType = new HashMap<>();
            for (UUID recette : menu.recettes()) {
                CoutRecette cout = couts.get(recette);
                if (cout == null) {
                    nonChiffrees.add(recette);
                    continue;
                }
                if (cout.estPartiel()) {
                    partielles.add(recette);
                }
                BigDecimal[] somme = parType.computeIfAbsent(cout.typePlat().orElse(recette), type -> new BigDecimal[]{BigDecimal.ZERO,
                        BigDecimal.ZERO});
                somme[0] = somme[0].add(cout.parPortion());
                somme[1] = somme[1].add(BigDecimal.ONE);
            }
            return parType.values().stream().map(somme -> somme[0].divide(somme[1], MathContext.DECIMAL64))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
    }
}
