package ca.vinaitsolution.vinafoodservice.configuration.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.CreerFormulaireCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.PublierFormulaireCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.RedigerFormulaireCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.CreerFormulaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.FabriqueChampsGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.PublierFormulaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.RedigerFormulaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.ListerFormulairesRequete;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire.ListerFormulairesGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.FormulaireVue;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.SaisieChampVue;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.SaisieFormulaireVue;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.CodeFormulaireDejaUtilise;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.FormulaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.FormulaireId;
import ca.vinaitsolution.vinafoodservice.configuration.doublure.FormulaireFabrique;
import ca.vinaitsolution.vinafoodservice.configuration.doublure.FormulaireMemoire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.configuration.doublure.VoisinsFixes;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Définition des formulaires (MT-06 b, règles 1 à 3) : champs contrôlés par champ, versions, publication. */
class CommandesFormulaireTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final FormulaireMemoire memoire = new FormulaireMemoire();
    private final VoisinsFixes catalogues = new VoisinsFixes();
    private final FabriqueChampsGestionnaire fabrique = new FabriqueChampsGestionnaire(catalogues);
    private final UUID sites = catalogues.catalogue("sites");

    @Test
    void doitCreerUnFormulaireEnBrouillonPuisLePublierParUneAutrePersonne() {
        // Arrange
        FormulaireId id = creer("iso", List.of(liste("site"), nombre("delai", "0", "90")));

        // Act
        new PublierFormulaireGestionnaire(memoire, horloge()).traiter(new PublierFormulaireCommande(locataire, id.valeur(),
                FormulaireFabrique.APPROBATRICE));

        // Assert
        List<FormulaireVue> formulaires = new ListerFormulairesGestionnaire(memoire).traiter(new ListerFormulairesRequete(locataire));
        assertThat(formulaires).singleElement().satisfies(vue -> {
            assertThat(vue.versions()).singleElement().satisfies(version -> {
                assertThat(version.publiePar()).contains("conseillere-2");
                assertThat(version.redigePar()).isEqualTo("conseillere-1");
                assertThat(version.champs()).extracting(champ -> champ.type()).containsExactly("LISTE", "NOMBRE");
            });
        });
    }

    @Test
    void doitRedigerLaVersionSuivante() {
        // Arrange
        FormulaireId id = creer("iso", List.of(liste("site")));
        new PublierFormulaireGestionnaire(memoire, horloge()).traiter(new PublierFormulaireCommande(locataire, id.valeur(),
                FormulaireFabrique.APPROBATRICE));

        // Act
        new RedigerFormulaireGestionnaire(memoire, fabrique, horloge()).traiter(new RedigerFormulaireCommande(locataire, id.valeur(),
                List.of(liste("site"), simple("note", "TEXTE")), FormulaireFabrique.AUTEURE));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().satisfies(formulaire -> assertThat(formulaire.versions()).hasSize(2));
    }

    @Test
    void doitSignalerToutesLesErreursDeChampsEnsemble() {
        // Arrange
        List<SaisieChampVue> champs = List.of(new SaisieChampVue(Optional.of("Mauvais"), Map.of(), Optional.of("INCONNU"), false,
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()), simple("a", "TEXTE"), simple("a", "DATE"),
                new SaisieChampVue(Optional.of("b"), Map.of("fr-CA", "B"), Optional.of("TEXTE"), false, Optional.of(0), Optional.empty(),
                        Optional.empty(), Optional.empty()),
                new SaisieChampVue(Optional.of("c"), Map.of("fr-CA", "C"), Optional.of("LISTE"), false, Optional.empty(), Optional.empty(),
                        Optional.empty(), Optional.of(UUID.randomUUID())));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creer("iso", champs))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("champs[0].code", "configuration.formulaire.champ-code-invalide"),
                        new ErreurChamp("champs[0].libelles", "configuration.formulaire.champ-libelle-requis"),
                        new ErreurChamp("champs[0].type", "configuration.formulaire.champ-type-inconnu"),
                        new ErreurChamp("champs[2].code", "configuration.formulaire.champ-code-en-double"),
                        new ErreurChamp("champs[3].contraintes", "configuration.formulaire.champ-contraintes-invalides"),
                        new ErreurChamp("champs[4].catalogue", "configuration.formulaire.champ-catalogue-inconnu"));
    }

    @Test
    void doitBornerLeNombreDeChamps() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creer("iso", Collections.nCopies(31, simple("a", "DATE"))))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("champs", "configuration.formulaire.champs-nombre-invalide"));
    }

    @Test
    void doitExigerUnCodeEtUnLibelleFrancais() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CreerFormulaireGestionnaire(memoire, fabrique, services())
                        .traiter(new CreerFormulaireCommande(locataire, new SaisieFormulaireVue(Optional.empty(), Map.of(), List.of()),
                                FormulaireFabrique.AUTEURE)))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("code", "configuration.formulaire.code-invalide"),
                        new ErreurChamp("libelles", "configuration.formulaire.libelle-requis"));
    }

    @Test
    void doitRefuserUnCodeDejaUtilise() {
        // Arrange
        creer("iso", List.of(simple("a", "DATE")));

        // Act & Assert
        assertThatExceptionOfType(CodeFormulaireDejaUtilise.class).isThrownBy(() -> creer("iso", List.of(simple("a", "DATE"))));
    }

    @Test
    void doitRefuserDeRedigerOuPublierUnFormulaireInconnu() {
        // Act & Assert
        assertThatExceptionOfType(FormulaireIntrouvable.class).isThrownBy(() -> new RedigerFormulaireGestionnaire(memoire, fabrique, horloge())
                .traiter(new RedigerFormulaireCommande(locataire, UUID.randomUUID(), List.of(simple("a", "DATE")), FormulaireFabrique.AUTEURE)));
    }

    @Test
    void doitRefuserDePublierUnFormulaireInconnu() {
        // Act & Assert
        assertThatExceptionOfType(FormulaireIntrouvable.class).isThrownBy(() -> new PublierFormulaireGestionnaire(memoire, horloge())
                .traiter(new PublierFormulaireCommande(locataire, UUID.randomUUID(), FormulaireFabrique.APPROBATRICE)));
    }

    private FormulaireId creer(String code, List<SaisieChampVue> champs) {
        return new CreerFormulaireGestionnaire(memoire, fabrique, services()).traiter(new CreerFormulaireCommande(locataire,
                new SaisieFormulaireVue(Optional.of(code), Map.of("fr-CA", "HACCP"), champs), FormulaireFabrique.AUTEURE));
    }

    private SaisieChampVue liste(String code) {
        return new SaisieChampVue(Optional.of(code), Map.of("fr-CA", code), Optional.of("LISTE"), true, Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.of(sites));
    }

    private static SaisieChampVue nombre(String code, String minimum, String maximum) {
        return new SaisieChampVue(Optional.of(code), Map.of("fr-CA", code), Optional.of("NOMBRE"), false, Optional.empty(),
                Optional.of(new BigDecimal(minimum)), Optional.of(new BigDecimal(maximum)), Optional.empty());
    }

    private static SaisieChampVue simple(String code, String type) {
        return new SaisieChampVue(Optional.of(code), Map.of("fr-CA", code), Optional.of(type), false, Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty());
    }

    private static CreerFormulaireGestionnaire.Services services() {
        return new CreerFormulaireGestionnaire.Services(UUID::randomUUID, horloge());
    }

    private static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return FormulaireFabrique.LE;
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.parse("2026-11-12");
            }
        };
    }
}
