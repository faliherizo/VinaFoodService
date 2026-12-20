package ca.vinaitsolution.vinafoodservice.traiteur.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsServiceLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ImputationTraiteurLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutServiceVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ImputationTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.CoutService;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ImputationTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.CoutsServiceRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ImputationTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CategorieImputation;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.ForfaitParPersonne;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TypeTraiteurId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat des ports de l'imputation des services de traiteur (ADR 0176), exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface ImputationTraiteurContrat {

    Acteur ADMINISTRATRICE = new Acteur("administratrice-fictive");
    Instant PLUS_TARD = MAINTENANT.plusSeconds(60);

    ImputationTraiteurRepository imputations();

    ImputationTraiteurLecture lecture();

    CoutsServiceRepository couts();

    CoutsServiceLecture lectureCouts();

    /** Dépôt des demandes : la clé du coût est celle d'une demande enregistrée. */
    DemandeTraiteurRepository demandes();

    private static ImputationTraiteur.Reglages reglages(CategorieImputation categorie, ForfaitParPersonne... forfaits) {
        return new ImputationTraiteur.Reglages(categorie, List.of(forfaits));
    }

    private static ForfaitParPersonne forfait(String montant) {
        return new ForfaitParPersonne(new TypeTraiteurId(UUID.randomUUID()), new BigDecimal(montant));
    }

    private ImputationTraiteur premiere(LocataireId locataire, ImputationTraiteur.Reglages reglages) {
        ImputationTraiteur imputation = ImputationTraiteur.parDefaut(locataire);
        imputation.remplacer(reglages, new Modification(VersionAgregat.INITIALE, ADMINISTRATRICE, MAINTENANT));
        imputations().enregistrer(imputation, VersionAgregat.INITIALE);
        return imputation;
    }

    private DemandeTraiteur servie(LocataireId locataire) {
        DemandeTraiteur demande = TraiteurFabrique.demande(locataire, new SiteId(UUID.randomUUID()));
        demandes().enregistrer(demande);
        DemandeTraiteur lue = demandes().charger(locataire, demande.identite().id()).orElseThrow();
        lue.accepter(TraiteurFabrique.acceptation(), CHEF, MAINTENANT, Optional.empty());
        lue.servir(CHEF, MAINTENANT);
        demandes().enregistrer(lue);
        return lue;
    }

    @Test
    default void doitNeRienRendreAUnTenantSansParametres() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act
        Optional<ImputationTraiteur> chargee = imputations().charger(locataire);

        // Assert
        assertThat(chargee).isEmpty();
        assertThat(lecture().imputation(locataire)).isEmpty();
    }

    @Test
    default void doitRelireLaCategorieEtLesForfaitsEnregistres() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ForfaitParPersonne buffet = forfait("12.5");
        ForfaitParPersonne cocktail = forfait("4");

        // Act
        premiere(locataire, reglages(CategorieImputation.ENGAGEMENT, buffet, cocktail));

        // Assert
        ImputationTraiteur relue = imputations().charger(locataire).orElseThrow();
        assertThat(relue.reglages().categorie()).isEqualTo(CategorieImputation.ENGAGEMENT);
        assertThat(relue.reglages().forfaits()).containsExactlyInAnyOrder(buffet, cocktail);
        assertThat(relue.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(relue.revision().auteur()).contains(ADMINISTRATRICE);
        assertThat(relue.revision().le()).isEqualTo(MAINTENANT);
        ImputationTraiteurVue vue = lecture().imputation(locataire).orElseThrow();
        assertThat(vue.categorie()).isEqualTo("ENGAGEMENT");
        assertThat(vue.version()).isEqualTo(1);
        assertThat(vue.forfaits()).containsExactlyInAnyOrder(new ImputationTraiteurVue.Forfait(buffet.type().valeur(),
                new BigDecimal("12.50")), new ImputationTraiteurVue.Forfait(cocktail.type().valeur(), new BigDecimal("4.00")));
    }

    @Test
    default void doitRemplacerLesForfaitsEnBlocSurLaVersionLue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        premiere(locataire, reglages(CategorieImputation.CONSOMMATION, forfait("3"), forfait("5")));
        ImputationTraiteur lue = imputations().charger(locataire).orElseThrow();
        ForfaitParPersonne seul = forfait("7.25");
        lue.remplacer(reglages(CategorieImputation.AUCUNE, seul), new Modification(new VersionAgregat(1), CHEF, PLUS_TARD));

        // Act
        imputations().enregistrer(lue, new VersionAgregat(1));

        // Assert
        ImputationTraiteur relue = imputations().charger(locataire).orElseThrow();
        assertThat(relue.reglages()).isEqualTo(reglages(CategorieImputation.AUCUNE, seul));
        assertThat(relue.revision().version()).isEqualTo(new VersionAgregat(2));
        assertThat(relue.revision().auteur()).contains(CHEF);
    }

    @Test
    default void doitRefuserUneEcritureSurUneVersionDepasseeEnNommantSonAuteur() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        premiere(locataire, reglages(CategorieImputation.CONSOMMATION));
        ImputationTraiteur tardive = ImputationTraiteur.parDefaut(locataire);
        tardive.remplacer(reglages(CategorieImputation.ENGAGEMENT), new Modification(VersionAgregat.INITIALE, CHEF, PLUS_TARD));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> imputations().enregistrer(tardive, VersionAgregat.INITIALE))
                .satisfies(refus -> {
                    assertThat(refus.sujetAuteur()).contains(ADMINISTRATRICE.sujet());
                    assertThat(imputations().charger(locataire).orElseThrow().reglages().categorie())
                            .isEqualTo(CategorieImputation.CONSOMMATION);
                });
    }

    @Test
    default void doitRefuserUneMiseAJourSurUneVersionDepassee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        premiere(locataire, reglages(CategorieImputation.CONSOMMATION, forfait("2")));
        ImputationTraiteur premiereLecture = imputations().charger(locataire).orElseThrow();
        ImputationTraiteur secondeLecture = imputations().charger(locataire).orElseThrow();
        premiereLecture.remplacer(reglages(CategorieImputation.ENGAGEMENT), new Modification(new VersionAgregat(1), CHEF, PLUS_TARD));
        imputations().enregistrer(premiereLecture, new VersionAgregat(1));
        secondeLecture.remplacer(reglages(CategorieImputation.AUCUNE), new Modification(new VersionAgregat(1), ADMINISTRATRICE, PLUS_TARD));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> imputations().enregistrer(secondeLecture, new VersionAgregat(1)))
                .satisfies(refus -> {
                    assertThat(refus.sujetAuteur()).contains(CHEF.sujet());
                    assertThat(imputations().charger(locataire).orElseThrow().reglages())
                            .isEqualTo(reglages(CategorieImputation.ENGAGEMENT));
                });
    }

    @Test
    default void doitConsignerLeCoutDUnServiceUneSeuleFois() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        DemandeTraiteur demande = servie(locataire);
        CoutService cout = CoutService.etablir(demande, new BigDecimal("18.4"), reglages(CategorieImputation.CONSOMMATION),
                MAINTENANT);
        CoutService rejoue = CoutService.etablir(demande, new BigDecimal("99"), reglages(CategorieImputation.ENGAGEMENT), PLUS_TARD);

        // Act
        List<Boolean> consignations = Stream.of(cout, rejoue).map(couts()::consigner).toList();

        // Assert
        assertThat(consignations).containsExactly(true, false);
        CoutServiceVue lu = lectureCouts().du(locataire, demande.identite().id()).orElseThrow();
        assertThat(lu.reference()).isEqualTo(cout.reference());
        assertThat(lu.categorie()).isEqualTo("CONSOMMATION");
        assertThat(lu.etabliLe()).isEqualTo(MAINTENANT);
        assertThat(lu.montants()).contains(new CoutServiceVue.Montants(new BigDecimal("18.40"), new BigDecimal("0.00"), 12,
                new BigDecimal("18.40")));
    }

    @Test
    default void doitTaireLeCoutDUnAutreTenantOuDUneDemandeNonChiffree() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        DemandeTraiteur demande = servie(locataire);
        couts().consigner(CoutService.etablir(demande, BigDecimal.ONE, reglages(CategorieImputation.CONSOMMATION), MAINTENANT));
        LocataireId autre = new LocataireId(UUID.randomUUID());
        DemandeTraiteur nonChiffree = servie(locataire);

        // Act
        List<Optional<CoutServiceVue>> lus = List.of(lectureCouts().du(autre, demande.identite().id()),
                lectureCouts().du(locataire, nonChiffree.identite().id()));

        // Assert
        assertThat(lus).allSatisfy(lu -> assertThat(lu).isEmpty());
        assertThat(imputations().charger(autre)).isEmpty();
    }
}
