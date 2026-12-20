package ca.vinaitsolution.vinafoodservice.traiteur.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.CoutService;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ImputationTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.ServiceTraiteurChiffre;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CategorieImputation;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.ForfaitParPersonne;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TypeTraiteurId;
import ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Domaine de l'imputation des services de traiteur (VF-48, ADR 0176) : catégories, forfaits, paramètres versionnés, coût de revient. */
class ImputationTraiteurDomaineTest {

    private static final TypeTraiteurId BUFFET = new TypeTraiteurId(UUID.randomUUID());
    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());

    @ParameterizedTest
    @CsvSource({"CONSOMMATION, true", "ENGAGEMENT, true", "AUCUNE, false"})
    void doitLireUneCategorieConnueEtDireSiElleImpute(String saisie, boolean estImputee) {
        // Act
        CategorieImputation categorie = CategorieImputation.lire(saisie);

        // Assert
        assertThat(categorie.name()).isEqualTo(saisie);
        assertThat(categorie.estImputee()).isEqualTo(estImputee);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "consommation", "FACTURE"})
    void doitRefuserUneCategorieAbsenteOuInconnueSurSonChamp(String saisie) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> CategorieImputation.lire(saisie))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("categorie",
                        "traiteur.imputation.categorie-invalide")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "12.5", "12.50", "1000", "1000.00"})
    void doitAdmettreUnForfaitDeZeroAMilleAuCent(String montant) {
        // Act
        ForfaitParPersonne forfait = new ForfaitParPersonne(BUFFET, new BigDecimal(montant));

        // Assert
        assertThat(forfait.montant()).isEqualByComparingTo(montant).hasScaleOf(2);
        assertThat(ForfaitParPersonne.estAdmis(new BigDecimal(montant))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "1000.01", "1.005"})
    void doitRefuserUnForfaitHorsBornesOuAuDelaDuCent(String montant) {
        // Arrange
        BigDecimal saisi = new BigDecimal(montant);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ForfaitParPersonne(BUFFET, saisi));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"-0.01", "1000.01", "1.005"})
    void doitNePasAdmettreUnForfaitAbsentHorsBornesOuAuDelaDuCent(String montant) {
        // Arrange
        BigDecimal saisi = montant == null ? null : new BigDecimal(montant);

        // Act
        boolean admis = ForfaitParPersonne.estAdmis(saisi);

        // Assert
        assertThat(admis).isFalse();
    }

    @Test
    void doitRefuserUnForfaitSansType() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new ForfaitParPersonne(null, BigDecimal.ONE));
    }

    @Test
    void doitDonnerAuTenantSansParametresLaConsommationSansForfait() {
        // Act
        ImputationTraiteur imputation = ImputationTraiteur.parDefaut(LOCATAIRE);

        // Assert
        assertThat(imputation.locataire()).isEqualTo(LOCATAIRE);
        assertThat(imputation.reglages().categorie()).isEqualTo(CategorieImputation.CONSOMMATION);
        assertThat(imputation.reglages().forfaits()).isEmpty();
        assertThat(imputation.reglages().forfait(BUFFET)).isEqualByComparingTo("0").hasScaleOf(2);
        assertThat(imputation.revision().version()).isEqualTo(VersionAgregat.INITIALE);
    }

    @Test
    void doitRendreLeForfaitDuTypeEtZeroPourUnTypeSansForfait() {
        // Arrange
        ImputationTraiteur.Reglages reglages = new ImputationTraiteur.Reglages(CategorieImputation.ENGAGEMENT,
                List.of(new ForfaitParPersonne(BUFFET, new BigDecimal("7.5"))));

        TypeTraiteurId sansForfait = new TypeTraiteurId(UUID.randomUUID());

        // Act
        List<BigDecimal> forfaits = List.of(reglages.forfait(BUFFET), reglages.forfait(sansForfait));

        // Assert
        assertThat(forfaits.get(0)).isEqualByComparingTo("7.50");
        assertThat(forfaits.get(1)).isEqualByComparingTo("0");
    }

    @ParameterizedTest
    @MethodSource("forfaitsRefuses")
    void doitRefuserDeuxForfaitsDuMemeTypeOuPlusDeCinquante(List<ForfaitParPersonne> forfaits) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ImputationTraiteur.Reglages(CategorieImputation.AUCUNE, forfaits));
    }

    @Test
    void doitExigerLaCategorieDesReglages() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new ImputationTraiteur.Reglages(null, List.of()));
    }

    @Test
    void doitRemplacerLesReglagesSurLaVersionLueEtRefuserUneVersionDepassee() {
        // Arrange
        ImputationTraiteur imputation = ImputationTraiteur.parDefaut(LOCATAIRE);
        ImputationTraiteur.Reglages nouveaux = new ImputationTraiteur.Reglages(CategorieImputation.AUCUNE, List.of());

        // Act
        imputation.remplacer(nouveaux, new Modification(VersionAgregat.INITIALE, CHEF, MAINTENANT));

        // Assert
        assertThat(imputation.reglages()).isEqualTo(nouveaux);
        assertThat(imputation.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(imputation.revision().auteur()).contains(CHEF);
        Modification depassee = new Modification(VersionAgregat.INITIALE, CHEF, MAINTENANT);
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> imputation.remplacer(nouveaux, depassee));
        assertThatNullPointerException().isThrownBy(() -> imputation.remplacer(null, depassee));
    }

    @Test
    void doitChiffrerUnServiceServiSurSesSortiesEtLeForfaitDeSonType() {
        // Arrange
        DemandeTraiteur servie = servie();
        ImputationTraiteur.Reglages tarif = new ImputationTraiteur.Reglages(CategorieImputation.CONSOMMATION,
                List.of(new ForfaitParPersonne(BUFFET, new BigDecimal("2.25"))));

        // Act
        CoutService cout = CoutService.etablir(servie, new BigDecimal("10.004"), tarif, MAINTENANT);

        // Assert
        assertThat(cout.identite()).isEqualTo(new CoutService.Identite(LOCATAIRE, servie.identite().id(), servie.identite().site()));
        assertThat(cout.chiffrage().valeurSorties()).isEqualByComparingTo("10.00").hasScaleOf(2);
        assertThat(cout.chiffrage().forfaitParPersonne()).isEqualByComparingTo("2.25");
        assertThat(cout.chiffrage().personnes()).isEqualTo(12);
        assertThat(cout.chiffrage().montant()).isEqualByComparingTo("37.00");
        assertThat(cout.categorie()).isEqualTo(CategorieImputation.CONSOMMATION);
        assertThat(cout.etabliLe()).isEqualTo(MAINTENANT);
    }

    @Test
    void doitDeriverLaReferenceDeLaDemandeEtPublierLImputation() {
        // Arrange
        UUID id = UUID.fromString("1a2b3c4d-0000-4000-8000-000000000001");
        SiteId site = new SiteId(UUID.randomUUID());
        CoutService cout = new CoutService(new CoutService.Identite(LOCATAIRE, new DemandeId(id), site),
                new CoutService.Chiffrage(BigDecimal.ONE, BigDecimal.ZERO, 3), CategorieImputation.ENGAGEMENT, MAINTENANT);

        // Act
        Optional<ServiceTraiteurChiffre> imputation = cout.imputation();

        // Assert
        assertThat(cout.reference()).isEqualTo("TRAITEUR-1A2B3C4D");
        assertThat(imputation).contains(new ServiceTraiteurChiffre(LOCATAIRE, id, site.valeur(), new ServiceTraiteurChiffre.Imputation(
                "ENGAGEMENT", new BigDecimal("1.00"), "TRAITEUR-1A2B3C4D", MAINTENANT)));
    }

    @Test
    void doitNeRienPublierPourLaCategorieAucuneNiPourUnCoutNul() {
        // Arrange
        CoutService.Identite identite = new CoutService.Identite(LOCATAIRE, new DemandeId(UUID.randomUUID()),
                new SiteId(UUID.randomUUID()));
        CoutService nonImpute = new CoutService(identite, new CoutService.Chiffrage(BigDecimal.TEN, BigDecimal.ONE, 2),
                CategorieImputation.AUCUNE, MAINTENANT);
        CoutService nul = new CoutService(identite, new CoutService.Chiffrage(BigDecimal.ZERO, BigDecimal.ZERO, 2),
                CategorieImputation.CONSOMMATION, MAINTENANT);

        // Act
        List<Optional<ServiceTraiteurChiffre>> imputations = List.of(nonImpute.imputation(), nul.imputation());

        // Assert
        assertThat(imputations).allSatisfy(imputation -> assertThat(imputation).isEmpty());
    }

    @Test
    void doitRefuserDeChiffrerUneDemandeQuiNEstPasServie() {
        // Arrange
        DemandeTraiteur acceptee = acceptee();
        ImputationTraiteur.Reglages tarif = ImputationTraiteur.parDefaut(LOCATAIRE).reglages();

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class)
                .isThrownBy(() -> CoutService.etablir(acceptee, BigDecimal.ZERO, tarif, MAINTENANT));
    }

    @ParameterizedTest
    @CsvSource({"-0.01, 0, 1", "0, -0.01, 1", "0, 0, 0", "0, 0, 501"})
    void doitRefuserUnChiffrageHorsBornes(String sorties, String forfait, int personnes) {
        // Arrange
        BigDecimal valeur = new BigDecimal(sorties);
        BigDecimal parPersonne = new BigDecimal(forfait);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new CoutService.Chiffrage(valeur, parPersonne, personnes));
    }

    @ParameterizedTest
    @MethodSource("constructionsIncompletes")
    void doitExigerChaqueElementDuCoutEtDeSonEvenement(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    private static Stream<Arguments> forfaitsRefuses() {
        ForfaitParPersonne forfait = new ForfaitParPersonne(BUFFET, BigDecimal.ONE);
        return Stream.of(Arguments.of(List.of(forfait, new ForfaitParPersonne(BUFFET, BigDecimal.TEN))),
                Arguments.of(Collections.nCopies(51, forfait)));
    }

    private static Stream<ThrowingCallable> constructionsIncompletes() {
        CoutService.Identite identite = new CoutService.Identite(LOCATAIRE, new DemandeId(UUID.randomUUID()),
                new SiteId(UUID.randomUUID()));
        CoutService.Chiffrage chiffrage = new CoutService.Chiffrage(BigDecimal.ONE, BigDecimal.ONE, 1);
        ServiceTraiteurChiffre.Imputation imputation = new ServiceTraiteurChiffre.Imputation("CONSOMMATION", BigDecimal.ONE, "R",
                Instant.EPOCH);
        ImputationTraiteur parDefaut = ImputationTraiteur.parDefaut(LOCATAIRE);
        UUID id = UUID.randomUUID();
        return Stream.of(() -> new CoutService.Identite(null, new DemandeId(id), new SiteId(id)),
                () -> new CoutService.Identite(LOCATAIRE, null, new SiteId(id)),
                () -> new CoutService.Identite(LOCATAIRE, new DemandeId(id), null),
                () -> new CoutService.Chiffrage(null, BigDecimal.ONE, 1),
                () -> new CoutService.Chiffrage(BigDecimal.ONE, null, 1),
                () -> new CoutService(null, chiffrage, CategorieImputation.AUCUNE, MAINTENANT),
                () -> new CoutService(identite, null, CategorieImputation.AUCUNE, MAINTENANT),
                () -> new CoutService(identite, chiffrage, null, MAINTENANT),
                () -> new CoutService(identite, chiffrage, CategorieImputation.AUCUNE, null),
                () -> new ServiceTraiteurChiffre(null, id, id, imputation),
                () -> new ServiceTraiteurChiffre(LOCATAIRE, null, id, imputation),
                () -> new ServiceTraiteurChiffre(LOCATAIRE, id, null, imputation),
                () -> new ServiceTraiteurChiffre(LOCATAIRE, id, id, null),
                () -> new ServiceTraiteurChiffre.Imputation(null, BigDecimal.ONE, "R", Instant.EPOCH),
                () -> new ServiceTraiteurChiffre.Imputation("C", null, "R", Instant.EPOCH),
                () -> new ServiceTraiteurChiffre.Imputation("C", BigDecimal.ONE, null, Instant.EPOCH),
                () -> new ServiceTraiteurChiffre.Imputation("C", BigDecimal.ONE, "R", null),
                () -> new ImputationTraiteur(null, parDefaut.reglages(), parDefaut.revision()),
                () -> new ImputationTraiteur(LOCATAIRE, null, parDefaut.revision()),
                () -> new ImputationTraiteur(LOCATAIRE, parDefaut.reglages(), null));
    }

    private static DemandeTraiteur acceptee() {
        DemandeTraiteur demande = DemandeTraiteur.deposer(TraiteurFabrique.identite(LOCATAIRE, new SiteId(UUID.randomUUID())),
                TraiteurFabrique.besoin(BUFFET), MAINTENANT);
        demande.accepter(TraiteurFabrique.acceptation(), CHEF, MAINTENANT, Optional.empty());
        return demande;
    }

    private static DemandeTraiteur servie() {
        DemandeTraiteur demande = acceptee();
        demande.servir(CHEF, MAINTENANT);
        return demande;
    }
}
