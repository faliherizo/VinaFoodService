package ca.vinaitsolution.vinafoodservice.menu.api.mappeur;

import ca.vinaitsolution.vinafoodservice.menu.api.dto.CoutPrevisionnelReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.GabaritMetsReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ParametresCoutReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.SubstitutionDemande;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.SubstitutionReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.VarianteServieDemande;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.VarianteServieReponse;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.ComposerRepasCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutPrevisionnelVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.GabaritMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ParametresCoutVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.StrategiesCoutVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutPrevisionnel;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsServi;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MontantPrevu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Ponderation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VarianteServie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariantesRepas;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Traduction du coût prévisionnel, des variantes servies et des paramètres du coût en réponses de l'API (VF-89). */
class CoutMenuMappeurTest {

    private final RecetteId saute = new RecetteId(UUID.fromString("00000000-0000-0000-0000-000000000001"));
    private final RecetteId tarte = new RecetteId(UUID.fromString("00000000-0000-0000-0000-000000000002"));
    private final RecetteId pate = new RecetteId(UUID.fromString("00000000-0000-0000-0000-000000000003"));
    private final RecetteId soupe = new RecetteId(UUID.fromString("00000000-0000-0000-0000-000000000004"));
    private final UUID lait = UUID.randomUUID();
    private final VarianteServie auLait = new VarianteServie(new TreeMap<>(Map.of(1, lait)));
    private final RepasDuCycle repas = new RepasDuCycle(1, new TypeRepasId(UUID.randomUUID()));

    @Test
    void doitRendreChaqueChoixServiAvecSonCoutSaPartEtLaCauseDUnCoutAbsentOuPartiel() {
        // Arrange
        VarianteServie retiree = new VarianteServie(new TreeMap<>(Map.of(2, UUID.randomUUID())));
        MenusCycle menus = new MenusCycle(new DureeCycle(7), Set.of(), new TreeMap<>(Map.of(repas, List.of(saute, tarte, pate, soupe))),
                Map.of(repas, new VariantesRepas(Map.of(saute, auLait, pate, retiree))));
        CoutPrevisionnelVue.Chiffres chiffres = new CoutPrevisionnelVue.Chiffres(Map.of(new MetsServi(saute, auLait),
                new CoutMets(new BigDecimal("2.00"), false), MetsServi.prevu(tarte), new CoutMets(new BigDecimal("1.00"), true)),
                Set.of(new MetsServi(pate, retiree)));
        BigDecimal quart = new BigDecimal("0.25");
        CoutPrevisionnel cout = new CoutPrevisionnel(new TreeMap<>(Map.of(repas, new CoutConvive(new MontantPrevu(new BigDecimal("0.75"), true),
                List.of(quart, quart, quart), Ponderation.PARTS_EGALES))), new TreeMap<>(Map.of(1, new MontantPrevu(new BigDecimal("0.75"),
                true))), new MontantPrevu(new BigDecimal("0.75"), true), Set.of(tarte, pate, soupe));

        // Act
        CoutPrevisionnelReponse reponse = CoutMenuMappeur.cout(new CoutPrevisionnelVue(LocalDate.parse("2026-12-04"),
                new CoutPrevisionnelVue.Strategie("popularite-observee", "parts-egales"), menus, chiffres, cout));

        // Assert
        assertThat(reponse.regle()).isEqualTo("parts-egales");
        assertThat(reponse.facteurs()).isEqualTo(new CoutPrevisionnelReponse.Facteurs("popularite-observee", 0, 1));
        assertThat(reponse.jours()).singleElement().extracting(jour -> jour.repas().getFirst().choix())
                .satisfies(choix -> assertThat(choix).extracting(CoutPrevisionnelReponse.Choix::cause)
                        .containsExactly(null, "COUT_PARTIEL", "VARIANTE_NON_PREVUE", "SANS_VERSION_ACTIVE"))
                .satisfies(choix -> assertThat(choix).extracting(CoutPrevisionnelReponse.Choix::part)
                        .containsExactly(new BigDecimal("0.2500"), new BigDecimal("0.2500"), new BigDecimal("0.2500"),
                                new BigDecimal("0.0000")))
                .satisfies(choix -> assertThat(choix.getFirst().substitutions()).containsExactly(new SubstitutionReponse(1, lait)))
                .satisfies(choix -> assertThat(choix.get(2).coutParPortion()).isNull());
        assertThat(reponse.mets()).extracting(CoutPrevisionnelReponse.Mets::recetteId).containsExactly(saute.valeur(), tarte.valeur());
        assertThat(reponse.metsIncomplets()).containsExactly(tarte.valeur(), pate.valeur(), soupe.valeur());
    }

    @Test
    void doitTrierLesMetsChiffresParRecettePuisParVariante() {
        // Arrange
        MenusCycle menus = new MenusCycle(new DureeCycle(7), Set.of(), new TreeMap<>(Map.of(repas, List.of(saute))));
        CoutPrevisionnelVue.Chiffres chiffres = new CoutPrevisionnelVue.Chiffres(Map.of(new MetsServi(saute, auLait),
                new CoutMets(BigDecimal.ONE, false), MetsServi.prevu(saute), new CoutMets(BigDecimal.TEN, false)), Set.of());
        CoutPrevisionnel cout = new CoutPrevisionnel(new TreeMap<>(), new TreeMap<>(), MontantPrevu.NUL, Set.of());

        // Act
        CoutPrevisionnelReponse reponse = CoutMenuMappeur.cout(new CoutPrevisionnelVue(LocalDate.parse("2026-12-04"),
                new CoutPrevisionnelVue.Strategie("parts-egales", "parts-egales"), menus, chiffres, cout));

        // Assert
        assertThat(reponse.mets()).extracting(mets -> mets.substitutions().size()).containsExactly(0, 1);
    }

    @Test
    void doitTrierDesVariantesDeMemeLongueurParRangNumeriquePuisParDenree() {
        // Arrange
        UUID premiere = UUID.fromString("00000000-0000-0000-0000-00000000000a");
        UUID seconde = UUID.fromString("00000000-0000-0000-0000-00000000000b");
        MenusCycle menus = new MenusCycle(new DureeCycle(7), Set.of(), new TreeMap<>(Map.of(repas, List.of(saute))));
        CoutPrevisionnelVue.Chiffres chiffres = new CoutPrevisionnelVue.Chiffres(Map.of(
                new MetsServi(saute, new VarianteServie(new TreeMap<>(Map.of(10, premiere)))), new CoutMets(BigDecimal.ONE, false),
                new MetsServi(saute, new VarianteServie(new TreeMap<>(Map.of(2, seconde)))), new CoutMets(BigDecimal.ONE, false),
                new MetsServi(saute, new VarianteServie(new TreeMap<>(Map.of(2, premiere)))), new CoutMets(BigDecimal.ONE, false)), Set.of());
        CoutPrevisionnel cout = new CoutPrevisionnel(new TreeMap<>(), new TreeMap<>(), MontantPrevu.NUL, Set.of());

        // Act
        CoutPrevisionnelReponse reponse = CoutMenuMappeur.cout(new CoutPrevisionnelVue(LocalDate.parse("2026-12-04"),
                new CoutPrevisionnelVue.Strategie("parts-egales", "parts-egales"), menus, chiffres, cout));

        // Assert
        assertThat(reponse.mets()).extracting(mets -> mets.substitutions().getFirst())
                .containsExactly(new SubstitutionReponse(2, premiere), new SubstitutionReponse(2, seconde), new SubstitutionReponse(10, premiere));
    }

    @Test
    void doitRendreLesVariantesParMetsPuisParRang() {
        // Arrange
        UUID farine = UUID.randomUUID();

        // Act
        List<VarianteServieReponse> variantes = CoutMenuMappeur.variantes(Map.of(tarte.valeur(), Map.of(2, farine, 1, lait),
                saute.valeur(), Map.of(1, lait)));

        // Assert
        assertThat(variantes).containsExactly(new VarianteServieReponse(saute.valeur(), List.of(new SubstitutionReponse(1, lait))),
                new VarianteServieReponse(tarte.valeur(), List.of(new SubstitutionReponse(1, lait), new SubstitutionReponse(2, farine))));
    }

    @Test
    void doitRendreUnGabaritEtSesDenreesNommeesOuNon() {
        // Arrange
        GabaritMetsVue vue = new GabaritMetsVue(saute.valeur(), 3, List.of(new GabaritMetsVue.Composante(1,
                new GabaritMetsVue.Denree(UUID.randomUUID(), Optional.of("Poulet")), List.of(new GabaritMetsVue.Denree(lait,
                Optional.empty())))));

        // Act
        GabaritMetsReponse reponse = CoutMenuMappeur.gabarit(vue);

        // Assert
        assertThat(reponse.version()).isEqualTo(3);
        assertThat(reponse.composantes()).singleElement().satisfies(composante -> {
            assertThat(composante.prevue().nom()).isEqualTo("Poulet");
            assertThat(composante.substituts()).containsExactly(new GabaritMetsReponse.Denree(lait, null));
        });
    }

    @Test
    void doitRendreLesParametresDuCout() {
        // Act
        ParametresCoutReponse reponse = CoutMenuMappeur.parametres(new StrategiesCoutVue(new ParametresCoutVue("popularite-observee", 2),
                "popularite-observee", List.of("parts-egales", "popularite-observee")));

        // Assert
        assertThat(reponse).isEqualTo(new ParametresCoutReponse("popularite-observee", 2, "popularite-observee",
                List.of("parts-egales", "popularite-observee")));
    }

    @Test
    void doitTraduireLesVariantesSaisiesEnGardantLesElementsAbsents() {
        // Arrange
        List<VarianteServieDemande> demandes = Arrays.asList(null, new VarianteServieDemande(saute.valeur(), null),
                new VarianteServieDemande(tarte.valeur(), Arrays.asList(null, new SubstitutionDemande(1, lait))));

        // Act
        List<ComposerRepasCommande.VarianteSaisie> saisies = CompositionMenuMappeur.variantesSaisies(demandes);

        // Assert
        assertThat(saisies).hasSize(3);
        assertThat(saisies.getFirst()).isNull();
        assertThat(saisies.get(1).substitutions()).isNull();
        assertThat(saisies.get(2).substitutions()).containsExactly(null, new ComposerRepasCommande.SubstitutionSaisie(1, lait));
        assertThat(CompositionMenuMappeur.variantesSaisies(null)).isEmpty();
    }
}
