package ca.vinaitsolution.vinafoodservice.pilotage.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiquePrixConvenu;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AnalyseFaussee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EcranAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.UniteSeuil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Prix facturé hors du prix convenu (VF-60, EF-63, ADR 0187) : tolérances en pourcentage et en montant toutes deux dépassées, tolérance
 * du contrat qui élargit celle du tenant, gravité, réglage borné du type et ligne de facture corrigée au contrôle des prix facturés.
 */
class PrixFacturesAnomaliesDomaineTest {

    private static PolitiquePrixConvenu.Tolerance tolerance(String pourcentage, String montant) {
        return new PolitiquePrixConvenu.Tolerance(new BigDecimal(pourcentage), new BigDecimal(montant));
    }

    private static BigDecimal q(String valeur) {
        return new BigDecimal(valeur);
    }

    @Test
    void doitMesurerUnPrixFactureAuDessusDuConvenuEnPourcentageEtSurLaLigne() {
        // Act
        Optional<PolitiquePrixConvenu.Ecart> ecart = PolitiquePrixConvenu.horsConvenu(q("88"), q("92"), q("3"), tolerance("2", "0"));

        // Assert
        assertThat(ecart).hasValueSatisfying(mesure -> {
            assertThat(mesure.pourcentage()).isEqualByComparingTo("4.5");
            assertThat(mesure.montant()).isEqualByComparingTo("12.00");
        });
    }

    @Test
    void doitSignerLEcartDUnPrixFactureAuDessousDuConvenu() {
        // Act
        Optional<PolitiquePrixConvenu.Ecart> ecart = PolitiquePrixConvenu.horsConvenu(q("88"), q("80"), q("2"), tolerance("2", "5"));

        // Assert
        assertThat(ecart).hasValueSatisfying(mesure -> {
            assertThat(mesure.pourcentage()).isEqualByComparingTo("9.1");
            assertThat(mesure.montant()).isEqualByComparingTo("-16.00");
        });
    }

    @ParameterizedTest(name = "facturé {1} pour {0} convenus, trois unités, tolérances {2} % et {3} : aucune anomalie")
    @CsvSource({
        "88, 89.76, 2, 0",
        "88, 92, 5, 0",
        "88, 92, 2, 12",
        "88, 88, 0, 0",
        "0, 92, 0, 0",
        "-1, 92, 0, 0",
    })
    void doitTolererUnEcartDansLUneDesDeuxTolerancesOuSansPrixConvenu(String convenu, String facture, String pourcentage, String montant) {
        // Act
        Optional<PolitiquePrixConvenu.Ecart> ecart = PolitiquePrixConvenu.horsConvenu(q(convenu), q(facture), q("3"),
                tolerance(pourcentage, montant));

        // Assert
        assertThat(ecart).isEmpty();
    }

    @Test
    void doitAppliquerLaPlusLargeDesTolerancesDuTenantEtDuContrat() {
        // Act
        List<BigDecimal> appliquees = List.of(PolitiquePrixConvenu.toleranceAppliquee(2, q("5.5")),
                PolitiquePrixConvenu.toleranceAppliquee(8, q("5.5")));

        // Assert
        assertThat(appliquees.get(0)).isEqualByComparingTo("5.5");
        assertThat(appliquees.get(1)).isEqualByComparingTo("8");
    }

    @ParameterizedTest(name = "écart {0} % à la tolérance {1} % : {2}")
    @CsvSource({
        "4.5, 2, AVERTISSEMENT",
        "6.0, 2, CRITIQUE",
        "16.4, 5.5, AVERTISSEMENT",
        "18.0, 5.5, CRITIQUE",
        "29.9, 0, AVERTISSEMENT",
        "30.0, 0, CRITIQUE",
    })
    void doitAvertirPuisDevenirCritiqueATroisFoisLaToleranceAppliqueeArrondieALEntierSuperieur(String ecart, String tolerance,
                                                                                              GraviteAlerte attendue) {
        // Act
        GraviteAlerte gravite = PolitiqueGraviteAnomalies.prixFacture(q(ecart), q(tolerance));

        // Assert
        assertThat(gravite).isEqualTo(attendue);
    }

    @Test
    void doitReglerLeTypeEnPourcentagePuisEnMontantDansSesBornes() {
        // Act
        ReglageAnomalie parDefaut = TypeAnomalie.PRIX_FACTURE_HORS_CONVENU.reglageParDefaut();

        // Assert
        assertThat(parDefaut).isEqualTo(new ReglageAnomalie(TypeAnomalie.PRIX_FACTURE_HORS_CONVENU, true, 2, 0));
        assertThat(TypeAnomalie.PRIX_FACTURE_HORS_CONVENU.seuil().unite()).isEqualTo(UniteSeuil.POURCENTAGE);
        assertThat(TypeAnomalie.PRIX_FACTURE_HORS_CONVENU.fenetre().unite()).isEqualTo(UniteSeuil.MONTANT);
        assertThat(new ReglageAnomalie(TypeAnomalie.PRIX_FACTURE_HORS_CONVENU, false, 100, 10_000).fenetre()).isEqualTo(10_000);
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new ReglageAnomalie(TypeAnomalie.PRIX_FACTURE_HORS_CONVENU, true, 101, 10_001))
                .satisfies(refus -> assertThat(refus.erreurs()).extracting(ErreurChamp::code)
                        .containsExactly(ReglageAnomalie.SEUIL_INVALIDE, ReglageAnomalie.MONTANT_INVALIDE));
        assertThat(TypeAnomalie.parNom("PRIX_FACTURE_HORS_CONVENU")).contains(TypeAnomalie.PRIX_FACTURE_HORS_CONVENU);
    }

    @Test
    void doitCorrigerUneLigneDeFactureAuControleDesPrixSansLaTracerAuJournal() {
        // Act
        EcranAnomalie ecran = NatureObjetAnomalie.FACTURE.ecran();

        // Assert
        assertThat(ecran).isEqualTo(EcranAnomalie.PRIX_FACTURES);
        assertThat(NatureObjetAnomalie.FACTURE.faussees()).containsExactly(AnalyseFaussee.RAPPORTS_COUTS);
        assertThat(NatureObjetAnomalie.deLaSaisie("finance.facture")).isEmpty();
    }
}
