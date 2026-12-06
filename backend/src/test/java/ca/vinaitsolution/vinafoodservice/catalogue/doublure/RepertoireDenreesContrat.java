package ca.vinaitsolution.vinafoodservice.catalogue.doublure;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.NutritionRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.PortionVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.LectureDenreesTropVaste;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.port.DenreeRepository;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.BaseNutritive;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CategorieId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FacteurConversion;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Nutriment;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ValeursNutritives;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat du port publié des denrées vues des recettes (VF-04), exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface RepertoireDenreesContrat {

    DenreeRepository denrees();

    RepertoireDenrees repertoire();

    /** Lait du tenant : unité principale, conversion en millilitres, allergène LAIT déclaré, version 2. */
    private Denree lait(LocataireId locataire, AllergeneId allergene, UniteId ml) {
        Denree denree = CatalogueFabrique.denree(locataire, "LAI-0002");
        denrees().ajouter(denree);
        Denree fichee = denree.modifier(CatalogueFabrique.fiche("LAI-0002", "Lait 2 %", new CategorieId(UUID.randomUUID()),
                Map.of(allergene, PresenceAllergene.CONTIENT)), CatalogueFabrique.surVersion(denree));
        Denree convertie = fichee.definirConversions(Map.of(ml, new FacteurConversion(new BigDecimal("0.001"))),
                CatalogueFabrique.surVersion(fichee));
        denrees().mettreAJour(convertie, denree.revision().version());
        return convertie;
    }

    @Test
    default void doitPublierLesValeursNutritivesParPortionAvecLaPortionDeclaree() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UniteId ml = CatalogueFabrique.unite();
        Denree convertie = lait(locataire, CatalogueFabrique.allergene(), ml);
        Denree lait = denrees().charger(locataire, convertie.id()).orElseThrow();
        ValeursNutritives valeurs = new ValeursNutritives(BaseNutritive.PORTION, Optional.of(new Quantite(new BigDecimal("250"), ml)),
                Map.of(Nutriment.ENERGIE, new BigDecimal("130"), Nutriment.CALCIUM, new BigDecimal("300.5")), Optional.empty());
        denrees().mettreAJour(lait.definirValeursNutritives(valeurs, CatalogueFabrique.surVersion(lait)), lait.revision().version());

        // Act
        List<DenreeRepertorieeVue> vues = repertoire().denrees(locataire, Set.of(lait.id().valeur()));

        // Assert
        NutritionRepertorieeVue nutrition = vues.getFirst().nutrition().orElseThrow();
        assertThat(nutrition.base()).isEqualTo("PORTION");
        assertThat(nutrition.portion()).map(PortionVue::uniteId).contains(ml.valeur());
        assertThat(nutrition.portion().map(PortionVue::valeur)).get().isEqualTo(new BigDecimal("250").setScale(nutrition.portion()
                .orElseThrow().valeur().scale()));
        assertThat(nutrition.nutriments()).containsOnlyKeys("ENERGIE", "CALCIUM");
        assertThat(nutrition.nutriments().get("CALCIUM")).isEqualByComparingTo("300.5");
    }

    @Test
    default void doitTaireLaNutritionDUneDenreeSansValeurs() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Denree lait = lait(locataire, CatalogueFabrique.allergene(), CatalogueFabrique.unite());

        // Act
        List<DenreeRepertorieeVue> vues = repertoire().denrees(locataire, Set.of(lait.id().valeur()));

        // Assert
        assertThat(vues).singleElement().extracting(DenreeRepertorieeVue::nutrition).isEqualTo(Optional.empty());
    }

    @Test
    default void doitRendreLaDenreeAvecSaCategorieSonUniteSesConversionsEtSesAllergenes() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        AllergeneId allergene = CatalogueFabrique.allergene();
        UniteId ml = CatalogueFabrique.unite();
        Denree lait = lait(locataire, allergene, ml);

        // Act
        List<DenreeRepertorieeVue> vues = repertoire().denrees(locataire, Set.of(lait.id().valeur(), UUID.randomUUID()));

        // Assert
        assertThat(vues).singleElement().satisfies(vue -> {
            assertThat(vue.code()).isEqualTo("LAI-0002");
            assertThat(vue.nom()).isEqualTo("Lait 2 %");
            assertThat(vue.estActive()).isTrue();
            assertThat(vue.categorieId()).isEqualTo(lait.contenu().fiche().categorie().valeur());
            assertThat(vue.unitePrincipaleId()).isEqualTo(lait.identite().unitePrincipale().valeur());
            assertThat(vue.conversions()).containsOnlyKeys(ml.valeur());
            assertThat(vue.conversions().get(ml.valeur())).isEqualByComparingTo("0.001");
            assertThat(vue.allergenes()).containsExactlyEntriesOf(Map.of(allergene.valeur(), "CONTIENT"));
        });
    }

    @Test
    default void doitRendreUneDenreeRetireeMaisNeJamaisLaProposer() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Denree denree = CatalogueFabrique.denree(locataire, "PRO-0001");
        denrees().ajouter(denree);
        denrees().mettreAJour(denree.retirer(CatalogueFabrique.surVersion(denree)), denree.revision().version());

        // Act
        List<DenreeRepertorieeVue> proposees = repertoire().rechercher(locataire, "poulet");

        // Assert
        assertThat(proposees).isEmpty();
        assertThat(repertoire().denrees(locataire, Set.of(denree.id().valeur()))).extracting(DenreeRepertorieeVue::estActive)
                .containsExactly(false);
    }

    @Test
    default void doitIsolerLesTenants() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        AllergeneId allergene = CatalogueFabrique.allergene();
        Denree lait = lait(locataire, allergene, CatalogueFabrique.unite());
        LocataireId autre = new LocataireId(UUID.randomUUID());

        // Act
        List<DenreeRepertorieeVue> vues = repertoire().denrees(autre, Set.of(lait.id().valeur()));

        // Assert
        assertThat(vues).isEmpty();
        assertThat(repertoire().contenantAllergene(autre, allergene.valeur().toString())).isEmpty();
        assertThat(repertoire().rechercher(autre, "lait")).isEmpty();
    }

    @Test
    default void doitRendreLesDenreesQuiDeclarentLAllergene() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        AllergeneId allergene = CatalogueFabrique.allergene();
        Denree lait = lait(locataire, allergene, CatalogueFabrique.unite());
        denrees().ajouter(CatalogueFabrique.denree(locataire, "PRO-0001"));

        // Act
        Set<UUID> contenant = repertoire().contenantAllergene(locataire, allergene.valeur().toString());

        // Assert
        assertThat(contenant).containsExactly(lait.id().valeur());
    }

    @Test
    default void doitProposerParNomOuCodeSansCasseTriesParNomEtBornes() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        IntStream.range(0, RepertoireDenrees.PROPOSITIONS_MAX + 2)
                .forEach(rang -> denrees().ajouter(CatalogueFabrique.denree(locataire, "PRO-" + (100 + rang))));
        lait(locataire, CatalogueFabrique.allergene(), CatalogueFabrique.unite());

        // Act
        List<DenreeRepertorieeVue> parCode = repertoire().rechercher(locataire, "lai-");

        // Assert
        assertThat(parCode).extracting(DenreeRepertorieeVue::nom).containsExactly("Lait 2 %");
        assertThat(repertoire().rechercher(locataire, "POULET")).hasSize(RepertoireDenrees.PROPOSITIONS_MAX);
        assertThat(repertoire().rechercher(locataire, "100%")).isEmpty();
    }

    @Test
    default void doitBornerLeNombreDIdentifiantsLus() {
        // Arrange
        Set<UUID> trop = IntStream.rangeClosed(0, RepertoireDenrees.IDENTIFIANTS_MAX).mapToObj(rang -> UUID.randomUUID())
                .collect(Collectors.toSet());
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(LectureDenreesTropVaste.class).isThrownBy(() -> repertoire().denrees(locataire, trop))
                .extracting(LectureDenreesTropVaste::code).isEqualTo(LectureDenreesTropVaste.CODE);
    }

    @Test
    default void doitRendreUneListeVideSansIdentifiant() {
        // Act
        List<DenreeRepertorieeVue> vues = repertoire().denrees(new LocataireId(UUID.randomUUID()), Set.of());

        // Assert
        assertThat(vues).isEmpty();
    }

    @Test
    default void doitRendreLesDenreesDesigneesParLeurCodeSansTenirCompteDeLaCasse() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Denree riz = CatalogueFabrique.denree(locataire, "RIZ-0001");
        denrees().ajouter(riz);
        denrees().ajouter(CatalogueFabrique.denree(locataire, "PAT-0002"));
        denrees().ajouter(CatalogueFabrique.denree(new LocataireId(UUID.randomUUID()), "INC-0003"));

        // Act
        List<DenreeRepertorieeVue> vues = repertoire().parCodes(locataire, Set.of("riz-0001", "INC-0003", "ZZZ-9999"));

        // Assert
        assertThat(vues).extracting(DenreeRepertorieeVue::id).containsExactly(riz.id().valeur());
    }

    @Test
    default void doitBornerLeNombreDeCodesLus() {
        // Arrange
        Set<String> trop = IntStream.rangeClosed(0, RepertoireDenrees.IDENTIFIANTS_MAX).mapToObj(rang -> "C-" + rang)
                .collect(Collectors.toSet());
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(LectureDenreesTropVaste.class).isThrownBy(() -> repertoire().parCodes(locataire, trop));
    }

    @Test
    default void doitRendreUneListeVideSansCode() {
        // Act
        List<DenreeRepertorieeVue> vues = repertoire().parCodes(new LocataireId(UUID.randomUUID()), Set.of());

        // Assert
        assertThat(vues).isEmpty();
    }
}
