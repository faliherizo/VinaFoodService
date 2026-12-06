package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutPublieVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.CalculPrevisionnel;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.cout.adaptateur.CoutsRecettesFinanceAdaptateur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.menu.adaptateur.MenusFinanceAdaptateur;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenuPublieVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Couches anticorruption du prévisionnel vers les menus approuvés et les coûts de revient publiés (VF-22, EF-52 ; ADR 0160). */
class SourcesBudgetsAdaptateursTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final SiteId SITE = new SiteId(UUID.randomUUID());
    private static final SemaineIso SEMAINE = SemaineIso.lire("2026-W49");

    @Test
    void doitServirChaqueRepasDesMenusApprouvesDeLaSemaine() {
        // Arrange
        UUID diner = UUID.randomUUID();
        UUID souper = UUID.randomUUID();
        UUID poulet = UUID.randomUUID();
        List<Object> demandes = new ArrayList<>();
        MenusFinanceAdaptateur adaptateur = new MenusFinanceAdaptateur((locataire, site, du, au) -> {
            demandes.addAll(List.of(site, du, au));
            return List.of(new MenuPublieVue(du, UUID.randomUUID(), 1, List.of(new MenuPublieVue.Repas(diner, List.of(poulet)),
                    new MenuPublieVue.Repas(souper, List.of()))));
        });

        // Act
        List<CalculPrevisionnel.MenuServi> menus = adaptateur.menus(LOCATAIRE, SITE, SEMAINE);

        // Assert
        assertThat(menus).containsExactly(new CalculPrevisionnel.MenuServi(LocalDate.of(2026, 11, 30), diner, List.of(poulet)),
                new CalculPrevisionnel.MenuServi(LocalDate.of(2026, 11, 30), souper, List.of()));
        assertThat(demandes).containsExactly(SITE.valeur().toString(), LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 6));
    }

    @Test
    void doitChiffrerLesRecettesParLotsAuLundiDeLaSemaine() {
        // Arrange
        Set<UUID> recettes = Stream.generate(UUID::randomUUID).limit(CoutsPublies.RECETTES_MAX + 1L).collect(Collectors.toSet());
        UUID plat = UUID.randomUUID();
        List<CoutsPublies.Demande> demandes = new ArrayList<>();
        CoutsRecettesFinanceAdaptateur adaptateur = new CoutsRecettesFinanceAdaptateur((locataire, demande) -> {
            demandes.add(demande);
            return demande.recettes().stream().map(recette -> new CoutPublieVue(recette, plat, new BigDecimal("2.50"), true,
                    Optional.empty())).toList();
        });

        // Act
        Map<UUID, CalculPrevisionnel.CoutRecette> couts = adaptateur.couts(LOCATAIRE, SITE, SEMAINE, recettes);

        // Assert
        assertThat(demandes).hasSize(2).allSatisfy(demande -> {
            assertThat(demande.site()).isEqualTo(SITE.valeur());
            assertThat(demande.jour()).isEqualTo(LocalDate.of(2026, 11, 30));
        });
        assertThat(couts).hasSize(CoutsPublies.RECETTES_MAX + 1).allSatisfy((recette, cout) ->
                assertThat(cout).isEqualTo(new CalculPrevisionnel.CoutRecette(Optional.of(plat), new BigDecimal("2.50"), true)));
    }

    @Test
    void doitLaisserSansTypeDePlatUneRecetteQuiNEnAPas() {
        // Arrange
        UUID recette = UUID.randomUUID();
        CoutsRecettesFinanceAdaptateur adaptateur = new CoutsRecettesFinanceAdaptateur((locataire, demande) ->
                List.of(new CoutPublieVue(recette, null, BigDecimal.ONE, false, Optional.empty())));

        // Act
        Map<UUID, CalculPrevisionnel.CoutRecette> couts = adaptateur.couts(LOCATAIRE, SITE, SEMAINE, Set.of(recette));

        // Assert
        assertThat(couts.get(recette).typePlat()).isEmpty();
    }
}
