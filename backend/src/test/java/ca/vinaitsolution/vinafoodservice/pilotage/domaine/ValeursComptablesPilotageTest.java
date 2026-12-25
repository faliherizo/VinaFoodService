package ca.vinaitsolution.vinafoodservice.pilotage.domaine;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Attribution;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Contribution;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ValeurPeriode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Rapports comptables (VF-51) : axes admis par rapport, mesure, valeur d'une période. */
class ValeursComptablesPilotageTest {

    @Test
    void doitAdmettreLesAxesPropresAChaqueRapportEtLesAxesCommunsATous() {
        // Act
        Map<TypeRapport, Set<AxeConsolidation>> axes = Arrays.stream(TypeRapport.values())
                .collect(Collectors.toMap(Function.identity(), TypeRapport::axes));

        // Assert
        assertThat(axes.get(TypeRapport.SERVI)).containsExactly(AxeConsolidation.RECETTE, AxeConsolidation.MENU, AxeConsolidation.SITE,
                AxeConsolidation.PRESTATAIRE, AxeConsolidation.ORGANISATION);
        assertThat(axes.get(TypeRapport.ACHATS)).containsExactly(AxeConsolidation.RECETTE, AxeConsolidation.SITE,
                AxeConsolidation.PRESTATAIRE, AxeConsolidation.ORGANISATION, AxeConsolidation.FOURNISSEUR, AxeConsolidation.FAMILLE);
        assertThat(axes.get(TypeRapport.VALEUR_INVENTAIRE)).containsExactly(AxeConsolidation.SITE, AxeConsolidation.PRESTATAIRE,
                AxeConsolidation.ORGANISATION);
        assertThat(axes.get(TypeRapport.COUT_CONVIVE)).isEqualTo(axes.get(TypeRapport.VALEUR_INVENTAIRE));
        assertThat(axes.get(TypeRapport.PERTES)).containsExactly(AxeConsolidation.RECETTE, AxeConsolidation.MENU, AxeConsolidation.SITE,
                AxeConsolidation.PRESTATAIRE, AxeConsolidation.ORGANISATION, AxeConsolidation.CAUSE, AxeConsolidation.CATEGORIE);
    }

    @ParameterizedTest
    @EnumSource(TypeRapport.class)
    void doitAdmettreExactementSesAxes(TypeRapport rapport) {
        // Act
        List<AxeConsolidation> admis = Arrays.stream(AxeConsolidation.values()).filter(rapport::admet).toList();

        // Assert
        assertThat(admis).containsExactlyInAnyOrderElementsOf(rapport.axes());
    }

    @Test
    void doitOffrirLaFamilleSansExigerLeTenantEntier() {
        // Act
        boolean exige = AxeConsolidation.FAMILLE.exigeLeTenantEntier();

        // Assert
        assertThat(exige).isFalse();
    }

    @ParameterizedTest
    @EnumSource(TypeRapport.class)
    void doitDireDOuViennentLesFaitsEtCeQuiDiviseLeMontant(TypeRapport rapport) {
        // Act
        List<Boolean> mesures = List.of(rapport.litLaProduction(), rapport.mesureUneQuantite(), rapport.mesureDesPresences(),
                rapport.estAttribuable());

        // Assert
        assertThat(mesures).containsExactly(rapport == TypeRapport.SERVI || rapport == TypeRapport.PERTES,
                rapport != TypeRapport.ACHATS && rapport != TypeRapport.VALEUR_INVENTAIRE, rapport == TypeRapport.COUT_CONVIVE,
                rapport == TypeRapport.SERVI);
    }

    @Test
    void doitApporterUneValeurEstimeeALaPeriodeA() {
        // Arrange
        ValeurPeriode valeur = new ValeurPeriode(new BigDecimal("40"), new BigDecimal("20"), true);

        // Act
        Contribution enA = valeur.contribution(false);

        // Assert
        assertThat(enA.montants()).isEqualTo(new Contribution.Montants(new BigDecimal("40"), BigDecimal.ZERO));
        assertThat(enA.quantites()).isEqualTo(new Contribution.Montants(new BigDecimal("20"), BigDecimal.ZERO));
        assertThat(enA.lacunes()).isEqualTo(new Contribution.Lacunes(true, false, 0, 0));
    }

    @Test
    void doitApporterUneValeurEstimeeALaPeriodeBSansAttribution() {
        // Arrange
        ValeurPeriode valeur = new ValeurPeriode(new BigDecimal("40"), new BigDecimal("20"), true);

        // Act
        Contribution enB = valeur.contribution(true);

        // Assert
        assertThat(enB.montants()).isEqualTo(new Contribution.Montants(BigDecimal.ZERO, new BigDecimal("40")));
        assertThat(enB.quantites()).isEqualTo(new Contribution.Montants(BigDecimal.ZERO, new BigDecimal("20")));
        assertThat(enB.lacunes()).isEqualTo(new Contribution.Lacunes(false, true, 0, 0));
        assertThat(enB.attribution()).isEqualTo(Attribution.NULLE);
    }

    @Test
    void doitRendreUnMontantSeulDefinitif() {
        // Act
        ValeurPeriode montant = ValeurPeriode.montant(new BigDecimal("12.5"));

        // Assert
        assertThat(montant).isEqualTo(new ValeurPeriode(new BigDecimal("12.5"), BigDecimal.ZERO, false));
        assertThat(montant.contribution(false).lacunes()).isEqualTo(Contribution.Lacunes.AUCUNE);
    }

    @Test
    void doitRefuserUneQuantiteNegative() {
        // Act & Assert
        assertThatThrownBy(() -> new ValeurPeriode(BigDecimal.ONE, BigDecimal.ONE.negate(), false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitExigerUnMontant() {
        // Act & Assert
        assertThatThrownBy(() -> new ValeurPeriode(null, BigDecimal.ONE, false)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitExigerUneQuantite() {
        // Act & Assert
        assertThatThrownBy(() -> new ValeurPeriode(BigDecimal.ONE, null, false)).isInstanceOf(NullPointerException.class);
    }
}
