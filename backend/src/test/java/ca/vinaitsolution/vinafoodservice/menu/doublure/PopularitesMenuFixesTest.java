package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PopularitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Doublure de la popularité prévue des repas, au même contrat que l'adaptateur vers la prévision. */
class PopularitesMenuFixesTest implements PopularitesMenuContrat {

    private final TypeRepasId diner = CompositionFabrique.typeRepas();
    private final TypePlatId casserole = CompositionFabrique.typePlat();
    private final TypePlatId dessert = CompositionFabrique.typePlat();
    private final PopularitesMenuFixes popularites = new PopularitesMenuFixes()
            .fixer(diner, Map.of(casserole, new BigDecimal("75.0"), dessert, new BigDecimal("25.0")));

    @Override
    public PopularitesMenu popularites() {
        return popularites;
    }

    @Override
    public JeuPopularites jeuPopularites() {
        return new JeuPopularites(new LocataireId(UUID.randomUUID()), MenuFabrique.site(),
                new PopularitesMenu.RepasAEstimer(new RepasDuCycle(1, diner), LocalDate.of(2026, 11, 16), Set.of(casserole, dessert)),
                new PopularitesMenu.RepasAEstimer(new RepasDuCycle(2, CompositionFabrique.typeRepas()), LocalDate.of(2026, 11, 17),
                        Set.of(casserole)));
    }
}
