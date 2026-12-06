package ca.vinaitsolution.vinafoodservice.pilotage.domaine;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RapportTropVaste;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Attribution;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Contribution;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CoutUnitaire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CoutsUnitaires;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.FaitServi;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LigneRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periodicite;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PermissionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PertesValorisees;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Valeurs du domaine des rapports (VF-24) : périodes, attribution séquentielle, pertes, arrondis d'une ligne. */
class ValeursPilotageTest {

    private static final LocalDate JOUR = LocalDate.of(2026, 11, 18);

    @ParameterizedTest
    @CsvSource({"QUOTIDIENNE, 2026-11-18, 2026-11-18", "HEBDOMADAIRE, 2026-11-16, 2026-11-22", "MENSUELLE, 2026-11-01, 2026-11-30",
            "TRIMESTRIELLE, 2026-10-01, 2026-12-31", "ANNUELLE, 2026-01-01, 2026-12-31"})
    void doitRendreLaPeriodeQuiContientLeJour(Periodicite periodicite, LocalDate debut, LocalDate fin) {
        // Act
        Periode periode = periodicite.periode(JOUR);

        // Assert
        assertThat(periode).isEqualTo(new Periode(debut, fin));
    }

    @Test
    void doitDecalerUnePeriodeVersLePasseEtLAvenir() {
        // Arrange
        Periode novembre = Periodicite.MENSUELLE.periode(JOUR);

        // Act
        Periode octobre = Periodicite.MENSUELLE.decaler(novembre, -1);

        // Assert
        assertThat(octobre).isEqualTo(new Periode(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)));
        assertThat(Periodicite.TRIMESTRIELLE.decaler(Periodicite.TRIMESTRIELLE.periode(JOUR), -1)).isEqualTo(new Periode(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 9, 30)));
        assertThat(Periodicite.HEBDOMADAIRE.decaler(Periodicite.HEBDOMADAIRE.periode(JOUR), 1).debut()).isEqualTo(LocalDate.of(2026, 11, 23));
    }

    @Test
    void doitBornerLeJourDeReferenceAAujourdhui() {
        // Arrange
        Periode novembre = new Periode(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

        // Act
        LocalDate passee = novembre.dateReference(LocalDate.of(2026, 12, 5));

        // Assert
        assertThat(passee).isEqualTo(LocalDate.of(2026, 11, 30));
        assertThat(novembre.dateReference(JOUR)).isEqualTo(JOUR);
        assertThat(novembre.dateReference(LocalDate.of(2026, 10, 2))).isEqualTo(LocalDate.of(2026, 11, 1));
    }

    @Test
    void doitRefuserDesValeursIncoherentes() {
        // Act
        Throwable periodeInversee = catchThrowable(() -> new Periode(JOUR, JOUR.minusDays(1)));

        // Assert
        assertThat(periodeInversee).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CoutUnitaire(new BigDecimal("-1"), false)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FaitServi(new BigDecimal("-1"), BigDecimal.ONE, CoutsUnitaires.dUnePeriode(Optional.empty())))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FaitServi(BigDecimal.ONE, new BigDecimal("-1"), CoutsUnitaires.dUnePeriode(Optional.empty())))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PertesValorisees(Optional.empty(), BigDecimal.ONE, false, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitAttribuerLaVariationAuxRecettesAuxIngredientsEtAuxPrix() {
        // Arrange
        // 100 portions en A à 2,00 $ ; 120 en B ; nouvelle version à 2,50 $ aux prix de A, 3,00 $ aux prix de B
        FaitServi fait = new FaitServi(new BigDecimal("100"), new BigDecimal("120"), new CoutsUnitaires(cout("2.00", false),
                cout("2.50", false), cout("3.00", true)));

        // Act
        Contribution contribution = fait.contribution();

        // Assert
        assertThat(contribution.montants().a()).isEqualByComparingTo("200");
        assertThat(contribution.montants().b()).isEqualByComparingTo("360");
        assertThat(contribution.attribution().recettes()).isEqualByComparingTo("40");
        assertThat(contribution.attribution().ingredients()).isEqualByComparingTo("60");
        assertThat(contribution.attribution().prix()).isEqualByComparingTo("60");
        assertThat(contribution.attribution().total()).isEqualByComparingTo("160");
        assertThat(contribution.lacunes()).isEqualTo(new Contribution.Lacunes(false, true, 0, 0));
    }

    @Test
    void doitPrendreLeCoutVoisinQuandUneVersionManque() {
        // Arrange
        // aucune version en A ; la version de B chiffre A et B
        CoutsUnitaires couts = new CoutsUnitaires(Optional.empty(), Optional.empty(), cout("4.00", false));

        // Act
        Contribution contribution = new FaitServi(new BigDecimal("10"), new BigDecimal("10"), couts).contribution();

        // Assert
        assertThat(couts.periodeA()).isEqualTo(cout("4.00", false));
        assertThat(couts.versionBAuxPrixA()).isEqualTo(cout("4.00", false));
        assertThat(contribution.attribution().prix()).isEqualByComparingTo("0");
        assertThat(contribution.attribution().ingredients()).isEqualByComparingTo("0");
        assertThat(contribution.montants().a()).isEqualByComparingTo("40");
    }

    @Test
    void doitCompterUnMetsServiSansCoutCommePartielEtNonChiffre() {
        // Arrange
        FaitServi sansCout = new FaitServi(new BigDecimal("5"), BigDecimal.ZERO, CoutsUnitaires.dUnePeriode(Optional.empty()));
        FaitServi servieEnBSeulement = new FaitServi(BigDecimal.ZERO, new BigDecimal("5"), CoutsUnitaires.dUnePeriode(Optional.empty()));
        FaitServi rienDeServi = new FaitServi(BigDecimal.ZERO, BigDecimal.ZERO, CoutsUnitaires.dUnePeriode(Optional.empty()));

        // Act
        Contribution.Lacunes enA = sansCout.contribution().lacunes();

        // Assert
        assertThat(enA).isEqualTo(new Contribution.Lacunes(true, false, 1, 0));
        assertThat(servieEnBSeulement.contribution().lacunes()).isEqualTo(new Contribution.Lacunes(false, true, 1, 0));
        assertThat(rienDeServi.contribution().lacunes()).isEqualTo(Contribution.Lacunes.AUCUNE);
    }

    @Test
    void doitPorterLesPertesSurLaPeriodeEtSignalerLesValeursManquantes() {
        // Arrange
        PertesValorisees valorisees = new PertesValorisees(Optional.of(new BigDecimal("12.50")), new BigDecimal("3"), false, 0);
        PertesValorisees partielles = new PertesValorisees(Optional.of(BigDecimal.ONE), BigDecimal.ZERO, true, 0);
        PertesValorisees sansValeur = new PertesValorisees(Optional.empty(), BigDecimal.ZERO, false, 2);
        PertesValorisees uneSansValeur = new PertesValorisees(Optional.of(BigDecimal.ONE), BigDecimal.ZERO, false, 1);

        // Act
        Contribution enA = valorisees.contribution(false);

        // Assert
        assertThat(enA.montants()).isEqualTo(new Contribution.Montants(new BigDecimal("12.50"), BigDecimal.ZERO));
        assertThat(enA.quantites().a()).isEqualByComparingTo("3");
        assertThat(valorisees.contribution(true).montants().b()).isEqualByComparingTo("12.50");
        assertThat(valorisees.contribution(true).quantites().b()).isEqualByComparingTo("3");
        assertThat(enA.lacunes()).isEqualTo(Contribution.Lacunes.AUCUNE);
        assertThat(partielles.contribution(false).lacunes().partielA()).isTrue();
        assertThat(sansValeur.contribution(true).lacunes()).isEqualTo(new Contribution.Lacunes(false, true, 0, 2));
        assertThat(uneSansValeur.contribution(false).lacunes().partielA()).isTrue();
    }

    @Test
    void doitArrondirUneLigneEtFaireAbsorberLArrondiParLesPrix() {
        // Arrange
        // 3 portions à 1/3 $ près ; écart exact non représentable au cent
        Contribution cumul = new Contribution(new Contribution.Montants(new BigDecimal("10.004"), new BigDecimal("12.336")),
                new Contribution.Montants(new BigDecimal("3"), new BigDecimal("3.0")),
                new Attribution(new BigDecimal("1.111"), new BigDecimal("0.555"), new BigDecimal("0.666")), Contribution.Lacunes.AUCUNE);

        // Act
        LigneRapport ligne = LigneRapport.de(cumul, true, true);

        // Assert
        assertThat(ligne.a().montant()).isEqualByComparingTo("10.00");
        assertThat(ligne.b().orElseThrow().montant()).isEqualByComparingTo("12.34");
        assertThat(ligne.b().orElseThrow().quantite()).isEqualByComparingTo("3");
        assertThat(ligne.a().coutUnitaire()).contains(new BigDecimal("3.33"));
        assertThat(ligne.ecart().orElseThrow().montant()).isEqualByComparingTo("2.34");
        assertThat(ligne.ecart().orElseThrow().pourcentage()).contains(new BigDecimal("23.4"));
        Attribution attribution = ligne.attribution().orElseThrow();
        assertThat(attribution.ingredients()).isEqualByComparingTo("0.56");
        assertThat(attribution.recettes()).isEqualByComparingTo("0.67");
        assertThat(attribution.prix()).isEqualByComparingTo("1.11");
        assertThat(attribution.total()).isEqualByComparingTo("2.34");
        assertThat(ligne.affichee()).isEqualTo(ligne.b().orElseThrow());
    }

    @Test
    void doitOmettreEcartEtAttributionSansComparaisonOuPourLesPertes() {
        // Arrange
        Contribution cumul = new Contribution(new Contribution.Montants(BigDecimal.ZERO, new BigDecimal("5")),
                new Contribution.Montants(BigDecimal.ZERO, BigDecimal.ZERO), Attribution.NULLE, Contribution.Lacunes.AUCUNE);

        // Act
        LigneRapport seule = LigneRapport.de(cumul, false, true);

        // Assert
        assertThat(seule.b()).isEmpty();
        assertThat(seule.ecart()).isEmpty();
        assertThat(seule.attribution()).isEmpty();
        assertThat(seule.a().coutUnitaire()).isEmpty();
        assertThat(seule.affichee()).isEqualTo(seule.a());
        assertThat(LigneRapport.de(cumul, true, false).attribution()).isEmpty();
        assertThat(LigneRapport.de(cumul, true, false).ecart().orElseThrow().pourcentage()).isEmpty();
    }

    @Test
    void doitMesurerLEcartAuCoutUnitaireDeReference() {
        // Arrange
        LigneRapport ligne = LigneRapport.de(new Contribution(new Contribution.Montants(new BigDecimal("30"), BigDecimal.ZERO),
                new Contribution.Montants(new BigDecimal("10"), BigDecimal.ZERO), Attribution.NULLE, Contribution.Lacunes.AUCUNE),
                false, true);
        LigneRapport reference = LigneRapport.de(new Contribution(new Contribution.Montants(new BigDecimal("50"), BigDecimal.ZERO),
                new Contribution.Montants(new BigDecimal("20"), BigDecimal.ZERO), Attribution.NULLE, Contribution.Lacunes.AUCUNE),
                false, true);
        LigneRapport vide = LigneRapport.de(Contribution.NULLE, false, true);

        // Act
        Optional<BigDecimal> ecart = ligne.ecartAuCoutUnitaire(reference);

        // Assert
        assertThat(ecart).contains(new BigDecimal("0.50"));
        assertThat(vide.ecartAuCoutUnitaire(reference)).isEmpty();
        assertThat(ligne.ecartAuCoutUnitaire(vide)).isEmpty();
    }

    @Test
    void doitCumulerLesContributionsEtLesLacunes() {
        // Arrange
        Contribution premiere = new Contribution(new Contribution.Montants(BigDecimal.ONE, BigDecimal.TEN), Contribution.Montants.AUCUN,
                new Attribution(BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO), new Contribution.Lacunes(true, false, 1, 0));
        Contribution seconde = new Contribution(new Contribution.Montants(BigDecimal.ONE, BigDecimal.ONE), Contribution.Montants.AUCUN,
                new Attribution(BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ONE), new Contribution.Lacunes(false, true, 0, 3));

        // Act
        Contribution cumul = premiere.plus(seconde);

        // Assert
        assertThat(cumul.montants()).isEqualTo(new Contribution.Montants(new BigDecimal("2"), new BigDecimal("11")));
        assertThat(cumul.attribution().total()).isEqualByComparingTo("3");
        assertThat(cumul.lacunes()).isEqualTo(new Contribution.Lacunes(true, true, 1, 3));
    }

    @Test
    void doitNommerLesInvariantsEtLesCodesDuModule() {
        // Act
        boolean organisationExigeLeTenant = AxeConsolidation.ORGANISATION.exigeLeTenantEntier();

        // Assert
        assertThat(organisationExigeLeTenant).isTrue();
        assertThat(AxeConsolidation.SITE.exigeLeTenantEntier()).isFalse();
        assertThat(TypeRapport.SERVI.estAttribuable()).isTrue();
        assertThat(TypeRapport.PERTES.estAttribuable()).isFalse();
        assertThat(PermissionPilotage.LIRE.code()).isEqualTo("pilotage.lire");
        assertThat(new SitePilotageIntrouvable().code()).isEqualTo(SitePilotageIntrouvable.CODE);
        assertThat(new RapportTropVaste().code()).isEqualTo("pilotage.rapport.trop-vaste");
    }

    private static Optional<CoutUnitaire> cout(String montant, boolean partiel) {
        return Optional.of(new CoutUnitaire(new BigDecimal(montant), partiel));
    }
}
