package ca.vinaitsolution.vinafoodservice.catalogue.application;

import ca.vinaitsolution.vinafoodservice.catalogue.application.critere.CriteresDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.DenreeLecture;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.LireDenreeRequete;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.LireReferencesRequete;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.ListerDenreesRequete;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.gestionnaire.LireDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.gestionnaire.LireReferencesGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.gestionnaire.ListerDenreesGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeDetailVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeResumeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.NutrimentVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ReferencesVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ValeursNutritivesVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.CatalogueHorsPortee;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.politique.PolitiqueValeursQuotidiennesSanteCanada;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.BaseNutritive;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Nutriment;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ValeursNutritives;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.CatalogueFabrique;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.DenreeLectureMemoire;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.DenreeRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Requêtes du catalogue sur doublures (VF-02, EF-29, EF-30) : recherche bornée, valeurs quotidiennes, listes de choix, portée. */
class RequetesCatalogueTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final DenreeRepositoryMemoire memoire = new DenreeRepositoryMemoire();
    private final DenreeLectureMemoire lecture = new DenreeLectureMemoire(memoire);
    private final ReferencesFixes references = new ReferencesFixes();

    @Test
    void doitPasserLesFiltresEtLaRechercheSansEspacesALaLecture() {
        // Arrange
        List<CriteresDenrees> recus = new ArrayList<>();
        ListerDenreesGestionnaire liste = new ListerDenreesGestionnaire(espion(recus), permission -> true);
        UUID categorie = UUID.randomUUID();

        // Act
        liste.traiter(new ListerDenreesRequete(locataire, Optional.of("  poulet "), new ListerDenreesRequete.Filtres(Optional.of(categorie),
                Optional.empty(), true), new Pagination(1, 10)));

        // Assert
        assertThat(recus).containsExactly(new CriteresDenrees(Optional.of("poulet"), Optional.of(categorie), Optional.empty(), true));
    }

    @Test
    void doitIgnorerUneRechercheBlanche() {
        // Arrange
        List<CriteresDenrees> recus = new ArrayList<>();
        ListerDenreesGestionnaire liste = new ListerDenreesGestionnaire(espion(recus), permission -> true);

        // Act
        liste.traiter(requete(Optional.of("   ")));

        // Assert
        assertThat(recus).extracting(CriteresDenrees::recherche).containsExactly(Optional.empty());
    }

    @Test
    void doitAdmettreUneRechercheDeCentCaracteres() {
        // Arrange
        ListerDenreesGestionnaire liste = new ListerDenreesGestionnaire(lecture, permission -> true);

        // Act
        Page<DenreeResumeVue> page = liste.traiter(requete(Optional.of("r".repeat(100))));

        // Assert
        assertThat(page.total()).isZero();
    }

    @Test
    void doitRefuserUneRechercheTropLongue() {
        // Arrange
        ListerDenreesGestionnaire liste = new ListerDenreesGestionnaire(lecture, permission -> true);
        ListerDenreesRequete requete = requete(Optional.of("r".repeat(101)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> liste.traiter(requete))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("recherche", "catalogue.recherche.trop-longue"));
    }

    @Test
    void doitEnrichirLesNutrimentsDuPourcentageDeLaValeurQuotidienne() {
        // Arrange
        Denree denree = CatalogueFabrique.denree(locataire, "PRO-0001");
        memoire.ajouter(denree);
        memoire.mettreAJour(denree.definirValeursNutritives(new ValeursNutritives(BaseNutritive.CENT_GRAMMES, Optional.empty(),
                Map.of(Nutriment.ENERGIE, new BigDecimal("120"), Nutriment.SODIUM, new BigDecimal("1150")), Optional.empty()),
                CatalogueFabrique.surVersion(denree)), VersionAgregat.INITIALE);
        LireDenreeGestionnaire fiche = new LireDenreeGestionnaire(lecture, permission -> true, new PolitiqueValeursQuotidiennesSanteCanada());

        // Act
        Optional<DenreeDetailVue> lue = fiche.traiter(new LireDenreeRequete(locataire, denree.id()));

        // Assert
        assertThat(lue.flatMap(DenreeDetailVue::valeursNutritives)).get()
                .extracting(ValeursNutritivesVue::reference, v -> v.nutriments().stream().map(NutrimentVue::pourcentageValeurQuotidienne).toList())
                .containsExactly(Optional.of("SANTE_CANADA"), List.of(Optional.empty(), Optional.of(50)));
    }

    @Test
    void doitRendreTelleQuelleUneFicheSansValeursNutritives() {
        // Arrange
        Denree denree = CatalogueFabrique.denree(locataire, "PRO-0001");
        memoire.ajouter(denree);
        LireDenreeGestionnaire fiche = new LireDenreeGestionnaire(lecture, permission -> true, new PolitiqueValeursQuotidiennesSanteCanada());

        // Act
        Optional<DenreeDetailVue> lue = fiche.traiter(new LireDenreeRequete(locataire, denree.id()));

        // Assert
        assertThat(lue).get().extracting(DenreeDetailVue::valeursNutritives, DenreeDetailVue::version)
                .containsExactly(Optional.empty(), 0L);
    }

    @Test
    void doitRendreLesListesDeChoixDesCataloguesDesignesEtLesFournisseurs() {
        // Arrange
        LireReferencesGestionnaire choix = new LireReferencesGestionnaire(references, references, permission -> true);

        // Act
        ReferencesVue vue = choix.traiter(new LireReferencesRequete(locataire));

        // Assert
        assertThat(vue).extracting(v -> v.categories().size(), v -> v.unites().size(), v -> v.allergenes().size(), v -> v.fournisseurs())
                .containsExactly(2, 4, 3, List.of(ReferencesFixes.DISTRIBUTEUR));
    }

    @Test
    void doitFermerLaListeHorsPortee() {
        // Arrange
        ListerDenreesGestionnaire liste = new ListerDenreesGestionnaire(lecture, permission -> false);
        ListerDenreesRequete requete = requete(Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(CatalogueHorsPortee.class).isThrownBy(() -> liste.traiter(requete));
    }

    @Test
    void doitFermerLaFicheHorsPortee() {
        // Arrange
        LireDenreeGestionnaire fiche = new LireDenreeGestionnaire(lecture, permission -> false, new PolitiqueValeursQuotidiennesSanteCanada());
        LireDenreeRequete requete = new LireDenreeRequete(locataire, new DenreeId(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(CatalogueHorsPortee.class).isThrownBy(() -> fiche.traiter(requete));
    }

    @Test
    void doitFermerLesListesDeChoixHorsPortee() {
        // Arrange
        LireReferencesGestionnaire choix = new LireReferencesGestionnaire(references, references, permission -> false);
        LireReferencesRequete requete = new LireReferencesRequete(locataire);

        // Act & Assert
        assertThatExceptionOfType(CatalogueHorsPortee.class).isThrownBy(() -> choix.traiter(requete));
    }

    private ListerDenreesRequete requete(Optional<String> recherche) {
        return new ListerDenreesRequete(locataire, recherche, new ListerDenreesRequete.Filtres(Optional.empty(), Optional.empty(), false),
                new Pagination(1, 10));
    }

    private DenreeLecture espion(List<CriteresDenrees> recus) {
        return new DenreeLecture() {
            @Override
            public Page<DenreeResumeVue> denrees(LocataireId tenant, CriteresDenrees criteres, Pagination pagination) {
                recus.add(criteres);
                return lecture.denrees(tenant, criteres, pagination);
            }

            @Override
            public Optional<DenreeDetailVue> denree(LocataireId tenant, DenreeId denree) {
                return lecture.denree(tenant, denree);
            }
        };
    }
}
