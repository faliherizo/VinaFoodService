package ca.vinaitsolution.vinafoodservice.catalogue.doublure;

import ca.vinaitsolution.vinafoodservice.catalogue.application.critere.CriteresDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.DenreeLecture;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeDetailVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeResumeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.NutrimentVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.PortionVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ValeursNutritivesVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.port.DenreeRepository;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CategorieId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** Contrat du port de lecture des denrées, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface DenreeLectureContrat {

    DenreeRepository denrees();

    DenreeLecture lecture();

    CriteresDenrees TOUTES = new CriteresDenrees(Optional.empty(), Optional.empty(), Optional.empty(), false);

    private Denree enregistrer(LocataireId locataire, Denree.Fiche fiche) {
        Denree denree = CatalogueFabrique.denree(locataire, fiche.code().valeur());
        denrees().ajouter(denree);
        Denree fichee = denree.modifier(fiche, CatalogueFabrique.surVersion(denree));
        denrees().mettreAJour(fichee, VersionAgregat.INITIALE);
        return fichee;
    }

    private Denree enregistrer(LocataireId locataire, String code, String nom) {
        return enregistrer(locataire, CatalogueFabrique.fiche(code, nom, new CategorieId(UUID.randomUUID()), Map.of()));
    }

    @Test
    default void doitListerLesDenreesDuTenantParNomPuisCodeEtPaginer() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        enregistrer(locataire, "C-3", "beurre");
        enregistrer(locataire, "B-2", "Avoine");
        enregistrer(locataire, "A-1", "Beurre");
        enregistrer(new LocataireId(UUID.randomUUID()), "Z-9", "Ail");

        // Act
        Page<DenreeResumeVue> page = lecture().denrees(locataire, TOUTES, new Pagination(1, 2));

        // Assert
        assertThat(page).extracting(p -> p.elements().stream().map(DenreeResumeVue::code).toList(), Page::total)
                .containsExactly(List.of("B-2", "A-1"), 3L);
    }

    @Test
    default void doitExclureLesDenreesRetireesSaufDemande() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        enregistrer(locataire, "A-1", "Avoine");
        Denree retiree = enregistrer(locataire, "B-2", "Beurre");
        denrees().mettreAJour(retiree.retirer(CatalogueFabrique.surVersion(retiree)), new VersionAgregat(1));

        // Act
        List<Page<DenreeResumeVue>> pages = List.of(lecture().denrees(locataire, TOUTES, new Pagination(1, 10)),
                lecture().denrees(locataire, new CriteresDenrees(Optional.empty(), Optional.empty(), Optional.empty(), true),
                        new Pagination(1, 10)));

        // Assert
        assertThat(pages).extracting(p -> p.elements().stream().map(d -> d.code() + ":" + d.estActive()).toList())
                .containsExactly(List.of("A-1:true"), List.of("A-1:true", "B-2:false"));
    }

    @Test
    default void doitFiltrerParCategorieEtParAllergene() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CategorieId laitiers = new CategorieId(UUID.randomUUID());
        AllergeneId lait = CatalogueFabrique.allergene();
        enregistrer(locataire, CatalogueFabrique.fiche("A-1", "Lait", laitiers, Map.of(lait, PresenceAllergene.CONTIENT)));
        enregistrer(locataire, CatalogueFabrique.fiche("B-2", "Yogourt", laitiers, Map.of()));
        enregistrer(locataire, CatalogueFabrique.fiche("C-3", "Biscuit", new CategorieId(UUID.randomUUID()),
                Map.of(lait, PresenceAllergene.TRACES)));

        // Act
        List<List<String>> codes = List.of(
                codes(locataire, new CriteresDenrees(Optional.empty(), Optional.of(laitiers.valeur()), Optional.empty(), false)),
                codes(locataire, new CriteresDenrees(Optional.empty(), Optional.empty(), Optional.of(lait.valeur()), false)),
                codes(locataire, new CriteresDenrees(Optional.empty(), Optional.of(laitiers.valeur()), Optional.of(lait.valeur()), false)));

        // Assert
        assertThat(codes).containsExactly(List.of("A-1", "B-2"), List.of("C-3", "A-1"), List.of("A-1"));
    }

    @Test
    default void doitChercherDansLeNomLeCodeEtLesCodesDesFournisseursSansTenirCompteDeLaCasse() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        enregistrer(locataire, "PRO-0001", "Poitrine de poulet");
        enregistrer(locataire, "LAI-0002", "Lait 2 %");
        Denree farine = enregistrer(locataire, "EPI-0003", "Farine");
        denrees().mettreAJour(farine.ajouterArticle(CatalogueFabrique.article(CatalogueFabrique.fournisseur(), "dn_44120", "20"),
                CatalogueFabrique.surVersion(farine)), new VersionAgregat(1));

        // Act
        List<List<String>> codes = List.of(codes(locataire, recherche("POULET")), codes(locataire, recherche("lai-")),
                codes(locataire, recherche("DN_44")), codes(locataire, recherche("2 %")), codes(locataire, recherche("_")),
                codes(locataire, recherche("x%")));

        // Assert
        assertThat(codes).containsExactly(List.of("PRO-0001"), List.of("LAI-0002"), List.of("EPI-0003"), List.of("LAI-0002"),
                List.of("EPI-0003"), List.of());
    }

    @Test
    default void doitCompterLesFournisseursDistinctsDesArticlesActifs() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Denree denree = DenreeRepositoryContrat.complete(denrees(), locataire, "LAI-0002");
        Denree retrait = denree.retirerArticle(denree.contenu().articles().get(0).id(), CatalogueFabrique.surVersion(denree));
        denrees().mettreAJour(retrait, denree.revision().version());

        // Act
        Page<DenreeResumeVue> page = lecture().denrees(locataire, TOUTES, new Pagination(1, 10));

        // Assert
        assertThat(page.elements()).extracting(DenreeResumeVue::nombreFournisseurs, d -> d.allergenes().size()).containsExactly(
                tuple(1, 2));
    }

    @Test
    default void doitRendreLaFicheCompleteEtSaVersion() {
        // Arrange
        Denree denree = DenreeRepositoryContrat.complete(denrees(), new LocataireId(UUID.randomUUID()), "LAI-0002");

        // Act
        Optional<DenreeDetailVue> fiche = lecture().denree(denree.locataire(), denree.id());

        // Assert
        assertThat(fiche).get().extracting(DenreeDetailVue::version, d -> d.valeursNutritives().map(ValeursNutritivesVue::base),
                d -> d.valeursNutritives().flatMap(ValeursNutritivesVue::portion).map(PortionVue::valeur),
                d -> d.valeursNutritives().map(v -> v.nutriments().stream().map(NutrimentVue::nutriment).toList()),
                d -> d.conversions().get(0).facteur().toPlainString(), d -> d.articles().stream().map(ArticleVue::codeProduit).toList(),
                d -> d.articles().get(0).facteur().toPlainString())
                .containsExactly(5L, Optional.of("PORTION"), Optional.of(new BigDecimal("250")),
                        Optional.of(List.of("ENERGIE", "SODIUM")), "0.001", List.of("DN-0", "DN-1"), "1");
    }

    @Test
    default void doitRendreUneFicheSansValeursNutritives() {
        // Arrange
        Denree denree = enregistrer(new LocataireId(UUID.randomUUID()), "A-1", "Avoine");

        // Act
        Optional<DenreeDetailVue> fiche = lecture().denree(denree.locataire(), denree.id());

        // Assert
        assertThat(fiche).get().extracting(DenreeDetailVue::valeursNutritives).isEqualTo(Optional.empty());
    }

    @Test
    default void doitNeRienRendreDUnAutreTenant() {
        // Arrange
        Denree denree = enregistrer(new LocataireId(UUID.randomUUID()), "A-1", "Avoine");

        // Act
        Optional<DenreeDetailVue> fiche = lecture().denree(new LocataireId(UUID.randomUUID()), denree.id());

        // Assert
        assertThat(fiche).isEmpty();
    }

    private List<String> codes(LocataireId locataire, CriteresDenrees criteres) {
        return lecture().denrees(locataire, criteres, new Pagination(1, 10)).elements().stream().map(DenreeResumeVue::code).toList();
    }

    private static CriteresDenrees recherche(String texte) {
        return new CriteresDenrees(Optional.of(texte), Optional.empty(), Optional.empty(), false);
    }
}
