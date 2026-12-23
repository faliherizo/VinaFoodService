package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsHistoriques;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutPublieVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CoutsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CoutUnitaire;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.cout.adaptateur.CoutsPilotageAdaptateur;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Coûts du rapport lus pour tous les sites à la fois (VF-81) : une demande au coût de revient par lot de 500 recettes distinctes et
 * de 200 sites, réponses rangées par site puis par recette.
 */
class CoutsPilotageAdaptateurTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final LocalDate VERSION = LocalDate.of(2026, 10, 31);
    private static final LocalDate PRIX = LocalDate.of(2026, 11, 30);

    private final List<CoutsHistoriques.DemandeSites> demandes = new ArrayList<>();
    /** Chaque recette coûte 1 $ la portion à chaque site, partielle au second site. */
    private final CoutsPilotageAdaptateur adaptateur = new CoutsPilotageAdaptateur((locataire, demande) -> {
        demandes.add(demande);
        Map<UUID, List<CoutPublieVue>> rendus = new HashMap<>();
        demande.recettes().forEach((site, recettes) -> rendus.put(site, recettes.stream().map(recette -> new CoutPublieVue(recette,
                UUID.randomUUID(), BigDecimal.ONE, site.equals(site(1)), Optional.empty())).toList()));
        return rendus;
    });

    @Test
    void doitDemanderTousLesSitesEnUneFoisEtRangerLesCoutsParSite() {
        // Arrange
        UUID poulet = UUID.randomUUID();
        UUID pouding = UUID.randomUUID();

        // Act
        Map<UUID, Map<UUID, CoutUnitaire>> couts = adaptateur.couts(LOCATAIRE, new CoutsPilotage.Demande(VERSION, PRIX,
                Map.of(site(0), Set.of(poulet, pouding), site(1), Set.of(poulet))));

        // Assert
        assertThat(demandes).singleElement().satisfies(demande -> {
            assertThat(demande.jourVersion()).isEqualTo(VERSION);
            assertThat(demande.jourPrix()).isEqualTo(PRIX);
            assertThat(demande.recettes()).isEqualTo(Map.of(site(0), Set.of(poulet, pouding), site(1), Set.of(poulet)));
        });
        assertThat(couts).isEqualTo(Map.of(site(0), Map.of(poulet, new CoutUnitaire(BigDecimal.ONE, false),
                        pouding, new CoutUnitaire(BigDecimal.ONE, false)),
                site(1), Map.of(poulet, new CoutUnitaire(BigDecimal.ONE, true))));
    }

    @Test
    void doitDecouperParLotsDeCinqCentsRecettesEtDeDeuxCentsSites() {
        // Arrange
        Set<UUID> recettes = IntStream.range(0, 501).mapToObj(rang -> new UUID(0xE1, rang)).collect(Collectors.toSet());
        Map<UUID, Set<UUID>> parSite = IntStream.range(0, 201).boxed().collect(Collectors.toMap(CoutsPilotageAdaptateurTest::site,
                rang -> recettes));

        // Act
        Map<UUID, Map<UUID, CoutUnitaire>> couts = adaptateur.couts(LOCATAIRE, new CoutsPilotage.Demande(VERSION, PRIX, parSite));

        // Assert
        assertThat(demandes).extracting(demande -> demande.recettes().size(), demande -> demande.toutes().size())
                .containsExactly(tuple(200, 500), tuple(1, 500),
                        tuple(200, 1), tuple(1, 1));
        assertThat(couts).hasSize(201).allSatisfy((site, duSite) -> assertThat(duSite).hasSize(501));
    }

    @Test
    void doitNeRienDemanderSansRecette() {
        // Act
        Map<UUID, Map<UUID, CoutUnitaire>> couts = adaptateur.couts(LOCATAIRE, new CoutsPilotage.Demande(VERSION, PRIX,
                Map.of(site(0), Set.of())));

        // Assert
        assertThat(couts).isEmpty();
        assertThat(demandes).isEmpty();
    }

    private static UUID site(int rang) {
        return new UUID(0xE0, rang);
    }
}
