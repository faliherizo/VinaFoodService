package ca.vinaitsolution.vinafoodservice.recette.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ActiverBrouillonCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.CreerRecetteCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierBrouillonCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierFicheRecetteCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.OuvrirVersionCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ActiverBrouillonGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.CreerRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.EditionRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ModifierBrouillonGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ModifierFicheRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.OuvrirVersionGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.validator.ContenuValidation;
import ca.vinaitsolution.vinafoodservice.recette.application.validator.FicheValidation;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.VersionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.BrouillonAbsent;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.IngredientNonConforme;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteHorsPortee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteIntrouvable;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Commandes du bottin (EF-01, EF-03 à EF-07) : portée, validation, versions, contrôle des denrées à l'activation. */
class CommandesRecetteTest {

    private static final UUID NOUVEL_ID = UUID.fromString("00000000-0000-4000-8000-000000000123");

    private final RecetteRepositoryMemoire recettes = new RecetteRepositoryMemoire();
    private final RecetteDoublures.Denrees denrees = RecetteDoublures.denrees();
    private final RecetteDoublures.References references = RecetteDoublures.references();
    private final HorlogeReglable horloge = new HorlogeReglable(RecetteFabrique.INSTANT);

    private EditionRecetteGestionnaire.Services services(RecetteDoublures.Portee portee) {
        return new EditionRecetteGestionnaire.Services(recettes, portee, horloge);
    }

    private CreerRecetteGestionnaire creation(RecetteDoublures.Portee portee) {
        return new CreerRecetteGestionnaire(services(portee), new FicheValidation(references), () -> NOUVEL_ID);
    }

    private Recette enregistree(Recette recette) {
        recettes.ajouter(recette);
        return recette;
    }

    private static ModifierBrouillonCommande.Saisie saisieComplete() {
        return new ModifierBrouillonCommande.Saisie(
                new ModifierBrouillonCommande.Portionnement(Optional.of(10), Optional.of(new ModifierBrouillonCommande.Portion(
                        Optional.of(new BigDecimal("0.2")), Optional.of(RecetteFabrique.KG.valeur()))),
                        Optional.of(new BigDecimal("5")), Optional.of(BigDecimal.TEN)),
                new ModifierBrouillonCommande.Cuisson(Optional.of(RecetteFabrique.FOUR.valeur()), Optional.of(20), Optional.of(35),
                        Optional.of(new BigDecimal("180"))),
                new ModifierBrouillonCommande.Maintien(Optional.of("Garder à 60 °C"), Optional.of(new BigDecimal("60")), Optional.of(120)),
                new ModifierBrouillonCommande.Lignes(List.of(
                        ingredient(RecetteFabrique.POULET.valeur(), "1.5", RecetteFabrique.KG.valeur(), Optional.empty()),
                        ingredient(RecetteFabrique.LAIT.valeur(), "500", RecetteFabrique.ML.valeur(), Optional.of("froid")),
                        ingredient(RecetteFabrique.FARINE.valeur(), "0.06", RecetteFabrique.KG.valeur(), Optional.empty())),
                        List.of("Saisir le poulet.", "Napper et cuire."),
                        List.of(new ModifierBrouillonCommande.UstensileSaisi(Optional.of(RecetteFabrique.LOUCHE.valeur()), Optional.of(1)))));
    }

    static ModifierBrouillonCommande.IngredientSaisi ingredient(UUID denree, String quantite, UUID unite, Optional<String> precision) {
        return new ModifierBrouillonCommande.IngredientSaisi(Optional.of(denree), Optional.of(new BigDecimal(quantite)), Optional.of(unite),
                precision);
    }

    @Test
    void doitCreerUneRecetteAvecSonPremierBrouillon() {
        // Arrange
        CreerRecetteCommande commande = new CreerRecetteCommande(RecetteFabrique.locataire(),
                CreerRecetteCommande.fiche("Crêpes", Optional.of(RecetteFabrique.VEGETARIEN.valeur())), Optional.of(8), RecetteFabrique.AUTEUR);

        // Act
        RecetteId id = creation(RecetteDoublures.Portee.complete()).traiter(commande);

        // Assert
        assertThat(id.valeur()).isEqualTo(NOUVEL_ID);
        Recette creee = recettes.charger(RecetteFabrique.locataire(), id).orElseThrow();
        assertThat(creee.fiche().typePlat()).isEqualTo(RecetteFabrique.VEGETARIEN);
        assertThat(creee.brouillon()).map(version -> version.contenu().portionnement().portionsBase().valeur()).contains(8);
        assertThat(creee.revision().le()).isEqualTo(RecetteFabrique.INSTANT);
        assertThat(creee.revision().auteur()).contains(RecetteFabrique.AUTEUR);
    }

    @Test
    void doitNommerChaqueChampFautifALaCreation() {
        // Arrange
        CreerRecetteCommande commande = new CreerRecetteCommande(RecetteFabrique.locataire(),
                CreerRecetteCommande.fiche("x", Optional.of(RecetteDoublures.RETIRE)), Optional.empty(), RecetteFabrique.AUTEUR);
        CreerRecetteGestionnaire gestionnaire = creation(RecetteDoublures.Portee.complete());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("nom", "recette.mets.nom-invalide"),
                        new ErreurChamp("typePlatId", "recette.type-plat.inconnu"),
                        new ErreurChamp("portionsBase", "recette.portions.invalides"));
    }

    @Test
    void doitExigerLaPermissionDEcrirePourCreer() {
        // Arrange
        CreerRecetteCommande commande = new CreerRecetteCommande(RecetteFabrique.locataire(),
                CreerRecetteCommande.fiche("Crêpes", Optional.empty()), Optional.of(8), RecetteFabrique.AUTEUR);
        CreerRecetteGestionnaire gestionnaire = creation(new RecetteDoublures.Portee(Set.of(PermissionRecette.LIRE,
                PermissionRecette.PROPOSER)));

        // Act & Assert
        assertThatExceptionOfType(RecetteHorsPortee.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitModifierLaFicheEtGarderUnTypeDePlatRetireQuIlPortaitDeja() {
        // Arrange
        Recette recette = enregistree(RecetteFabrique.nouvelle("Crêpes").modifierFiche(new Recette.Fiche(
                RecetteFabrique.nouvelle("Crêpes").fiche().nom(), new TypePlatId(RecetteDoublures.RETIRE)), RecetteFabrique.modification(0)));
        ModifierFicheRecetteGestionnaire gestionnaire = new ModifierFicheRecetteGestionnaire(services(RecetteDoublures.Portee.complete()),
                new FicheValidation(references));

        // Act
        VersionAgregat version = gestionnaire.traiter(new ModifierFicheRecetteCommande(recette.locataire(), recette.id(),
                new ModifierFicheRecetteCommande.Saisie("Crêpes fines", Optional.of(RecetteDoublures.RETIRE)), new VersionAgregat(1),
                RecetteFabrique.AUTEUR));

        // Assert
        assertThat(version).isEqualTo(new VersionAgregat(2));
        assertThat(recettes.charger(recette.locataire(), recette.id())).map(lue -> lue.fiche().nom().valeur()).contains("Crêpes fines");
    }

    @Test
    void doitRefuserUnTypeDePlatAbsentOuInconnu() {
        // Arrange
        Recette recette = enregistree(RecetteFabrique.nouvelle("Crêpes"));
        ModifierFicheRecetteGestionnaire gestionnaire = new ModifierFicheRecetteGestionnaire(services(RecetteDoublures.Portee.complete()),
                new FicheValidation(references));
        ModifierFicheRecetteCommande commande = new ModifierFicheRecetteCommande(recette.locataire(), recette.id(),
                new ModifierFicheRecetteCommande.Saisie("Crêpes", Optional.empty()), VersionAgregat.INITIALE, RecetteFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("typePlatId", "recette.type-plat.inconnu"));
    }

    @Test
    void doitRendreIntrouvableUneRecetteInconnue() {
        // Arrange
        OuvrirVersionGestionnaire gestionnaire = new OuvrirVersionGestionnaire(services(RecetteDoublures.Portee.complete()));
        OuvrirVersionCommande commande = new OuvrirVersionCommande(RecetteFabrique.locataire(), new RecetteId(UUID.randomUUID()),
                VersionAgregat.INITIALE, RecetteFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(RecetteIntrouvable.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitOuvrirUneVersionEtRendreSonNumero() {
        // Arrange
        Recette recette = enregistree(RecetteFabrique.active("Poulet"));
        horloge.avancer(Duration.ofHours(1));

        // Act
        OuvrirVersionGestionnaire.Ouverture ouverture = new OuvrirVersionGestionnaire(services(RecetteDoublures.Portee.complete()))
                .traiter(new OuvrirVersionCommande(recette.locataire(), recette.id(), new VersionAgregat(2), RecetteFabrique.AUTEUR));

        // Assert
        assertThat(ouverture).isEqualTo(new OuvrirVersionGestionnaire.Ouverture(2, new VersionAgregat(3)));
        assertThat(recettes.charger(recette.locataire(), recette.id()).orElseThrow().brouillon())
                .map(version -> version.jalons().creeeLe()).contains(RecetteFabrique.INSTANT.plusSeconds(3600));
    }

    @Test
    void doitEnregistrerLeBrouillonValide() {
        // Arrange
        Recette recette = enregistree(RecetteFabrique.nouvelle("Poulet"));
        ModifierBrouillonGestionnaire gestionnaire = new ModifierBrouillonGestionnaire(services(RecetteDoublures.Portee.complete()),
                new ContenuValidation(references, denrees));

        // Act
        VersionAgregat version = gestionnaire.traiter(new ModifierBrouillonCommande(recette.locataire(), recette.id(), saisieComplete(),
                VersionAgregat.INITIALE, RecetteFabrique.AUTEUR));

        // Assert
        assertThat(version).isEqualTo(new VersionAgregat(1));
        assertThat(recettes.charger(recette.locataire(), recette.id()).orElseThrow().brouillon()).map(VersionRecette::contenu)
                .contains(RecetteFabrique.complet());
    }

    @Test
    void doitRefuserDeModifierUnBrouillonAbsent() {
        // Arrange
        Recette recette = enregistree(RecetteFabrique.active("Poulet"));
        ModifierBrouillonGestionnaire gestionnaire = new ModifierBrouillonGestionnaire(services(RecetteDoublures.Portee.complete()),
                new ContenuValidation(references, denrees));
        ModifierBrouillonCommande commande = new ModifierBrouillonCommande(recette.locataire(), recette.id(), saisieComplete(),
                new VersionAgregat(2), RecetteFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(BrouillonAbsent.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitActiverLeBrouillonDontLesDenreesSontActivesEtConvertibles() {
        // Arrange
        Recette recette = enregistree(RecetteFabrique.nouvelle("Poulet").modifierBrouillon(RecetteFabrique.complet(),
                RecetteFabrique.modification(0)));

        // Act
        VersionAgregat version = activation(RecetteDoublures.Portee.complete()).traiter(new ActiverBrouillonCommande(recette.locataire(),
                recette.id(), new VersionAgregat(1), RecetteFabrique.AUTEUR));

        // Assert
        assertThat(version).isEqualTo(new VersionAgregat(2));
        assertThat(recettes.charger(recette.locataire(), recette.id()).orElseThrow().version(1)).map(VersionRecette::etat)
                .contains(EtatVersion.ACTIVE);
    }

    @Test
    void doitRefuserDActiverUneRecetteDontUneDenreeEstRetireeOuInconnue() {
        // Arrange
        Recette recette = enregistree(RecetteFabrique.nouvelle("Poulet").modifierBrouillon(RecetteFabrique.complet(),
                RecetteFabrique.modification(0)));
        DenreeIngredientVue lait = denrees.denrees(recette.locataire(), Set.of(RecetteFabrique.LAIT.valeur()))
                .get(RecetteFabrique.LAIT.valeur());
        denrees.ajouter(new DenreeIngredientVue(lait.id(), lait.code(), lait.nom(), false, lait.categorieId(), lait.unitePrincipaleId(), lait.conversions(),
                lait.allergenes()));
        ActiverBrouillonCommande commande = new ActiverBrouillonCommande(recette.locataire(), recette.id(), new VersionAgregat(1),
                RecetteFabrique.AUTEUR);
        ActiverBrouillonGestionnaire gestionnaire = activation(RecetteDoublures.Portee.complete());

        // Act & Assert
        assertThatExceptionOfType(IngredientNonConforme.class).isThrownBy(() -> gestionnaire.traiter(commande))
                .extracting(IngredientNonConforme::code).isEqualTo("recette.ingredient.denree-retiree");
    }

    @Test
    void doitRefuserDActiverUneRecetteDontUneDenreeADisparuDuCatalogue() {
        // Arrange
        Recette recette = enregistree(RecetteFabrique.nouvelle("Poulet").modifierBrouillon(RecetteFabrique.complet(),
                RecetteFabrique.modification(0)));
        ActiverBrouillonCommande commande = new ActiverBrouillonCommande(recette.locataire(), recette.id(), new VersionAgregat(1),
                RecetteFabrique.AUTEUR);
        ActiverBrouillonGestionnaire gestionnaire = new ActiverBrouillonGestionnaire(services(RecetteDoublures.Portee.complete()),
                new RecetteDoublures.Denrees());

        // Act & Assert
        assertThatExceptionOfType(IngredientNonConforme.class).isThrownBy(() -> gestionnaire.traiter(commande))
                .extracting(IngredientNonConforme::code).isEqualTo("recette.ingredient.denree-retiree");
    }

    @Test
    void doitRefuserDActiverUneRecetteDontLaConversionADisparu() {
        // Arrange
        Recette recette = enregistree(RecetteFabrique.nouvelle("Poulet").modifierBrouillon(RecetteFabrique.complet(),
                RecetteFabrique.modification(0)));
        DenreeIngredientVue lait = denrees.denrees(recette.locataire(), Set.of(RecetteFabrique.LAIT.valeur()))
                .get(RecetteFabrique.LAIT.valeur());
        denrees.ajouter(new DenreeIngredientVue(lait.id(), lait.code(), lait.nom(), true, lait.categorieId(), lait.unitePrincipaleId(), Map.of(),
                lait.allergenes()));
        ActiverBrouillonCommande commande = new ActiverBrouillonCommande(recette.locataire(), recette.id(), new VersionAgregat(1),
                RecetteFabrique.AUTEUR);
        ActiverBrouillonGestionnaire gestionnaire = activation(RecetteDoublures.Portee.complete());

        // Act & Assert
        assertThatExceptionOfType(IngredientNonConforme.class).isThrownBy(() -> gestionnaire.traiter(commande))
                .extracting(IngredientNonConforme::code).isEqualTo("recette.ingredient.unite-sans-conversion");
    }

    @Test
    void doitReserverLActivationALaPermissionDApprouver() {
        // Arrange
        Recette recette = enregistree(RecetteFabrique.nouvelle("Poulet"));
        ActiverBrouillonCommande commande = new ActiverBrouillonCommande(recette.locataire(), recette.id(), VersionAgregat.INITIALE,
                RecetteFabrique.AUTEUR);
        ActiverBrouillonGestionnaire gestionnaire = activation(new RecetteDoublures.Portee(Set.of(PermissionRecette.PROPOSER)));

        // Act & Assert
        assertThatExceptionOfType(RecetteHorsPortee.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    private ActiverBrouillonGestionnaire activation(RecetteDoublures.Portee portee) {
        return new ActiverBrouillonGestionnaire(services(portee), denrees);
    }
}
