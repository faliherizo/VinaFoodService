package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.integration.application.port.PasserelleComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ComptabiliteFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.PasserelleComptableContrat;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.comptable.adaptateur.ConnecteurComptableSimuleAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.config.ConfigurationSimulationComptable;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.proprietes.ProprietesSimulationComptable;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Serveur comptable simulé des tirs de mesure (VF-41, ADR 0169) : même contrat que les autres stratégies, volumes paramétrés et
 * bornés, moitié des lignes « depuis » un instant, latence interrompue rendue comme une coupure réseau, profil {@code perf} seul.
 */
class ConnecteurComptableSimuleAdaptateurTest implements PasserelleComptableContrat {

    private final ConnecteurComptableSimuleAdaptateur simule = new ConnecteurComptableSimuleAdaptateur(
            new HorlogeReglable(EchangesFabrique.LE), new ProprietesSimulationComptable(6, 4, 3, 2, Duration.ZERO));

    @Override
    public PasserelleComptable passerelle() {
        return simule;
    }

    @Override
    public ConnecteurComptable connecteurComptable() {
        return ComptabiliteFabrique.connecteur(EchangesFabrique.locataire(), ConnecteurComptableSimuleAdaptateur.CODE);
    }

    @Test
    void doitRendreLesVolumesParametresEtLaMoitieDepuisUnInstant() {
        // Arrange
        List<BudgetExterneVue> budgets = simule.budgets(connecteurComptable(), Optional.empty());

        // Act
        List<BudgetExterneVue> modifies = simule.budgets(connecteurComptable(), Optional.of(EchangesFabrique.LE));

        // Assert
        assertThat(budgets).hasSize(6).extracting(BudgetExterneVue::centreCouts).containsOnly("CC-SIM-0001", "CC-SIM-0002",
                "CC-SIM-0003", "CC-SIM-0004");
        assertThat(modifies).extracting(BudgetExterneVue::reference).containsExactly("BUD-SIM-00002", "BUD-SIM-00004", "BUD-SIM-00006");
        assertThat(simule.factures(connecteurComptable(), Optional.empty())).extracting(FactureExterneVue::fournisseur)
                .containsOnly("FRN-SIM-01").hasSize(3);
        assertThat(simule.paiements(connecteurComptable(), Optional.empty())).extracting(PaiementExterneVue::numeroFacture)
                .containsExactly("F-SIM-00001", "F-SIM-00002");
        assertThat(simule.exigeAdresse()).isFalse();
    }

    @Test
    void doitBornerLesVolumesEtDonnerDesDefauts() {
        // Act
        List<ProprietesSimulationComptable> reglages = List.of(new ProprietesSimulationComptable(0, -1, 0, 0, null),
                new ProprietesSimulationComptable(9_999, 9_999, 9_999, 9_999, Duration.ofSeconds(-1)));

        // Assert
        ProprietesSimulationComptable defauts = reglages.getFirst();
        ProprietesSimulationComptable bornees = reglages.getLast();
        assertThat(List.of(defauts.budgets(), defauts.centres(), defauts.factures(), defauts.paiements()))
                .containsExactly(200, 20, 200, 200);
        assertThat(defauts.latence()).isEqualTo(Duration.ofMillis(50));
        assertThat(List.of(bornees.budgets(), bornees.centres(), bornees.factures(), bornees.paiements())).containsOnly(5_000);
        assertThat(bornees.latence()).isEqualTo(Duration.ofMillis(50));
    }

    @Test
    void doitRendreUneInterruptionCommeUneCoupureReseau() {
        // Arrange
        ConnecteurComptableSimuleAdaptateur lent = new ConnecteurComptableSimuleAdaptateur(new HorlogeReglable(EchangesFabrique.LE),
                new ProprietesSimulationComptable(1, 1, 1, 1, Duration.ofSeconds(5)));
        Thread.currentThread().interrupt();

        // Act
        Throwable echec = catchThrowable(() -> lent.tester(connecteurComptable()));

        // Assert
        boolean interruptionRetablie = Thread.interrupted();
        assertThat(interruptionRetablie).isTrue();
        assertThat(echec).isInstanceOfSatisfying(EchangeEchoue.class, coupure -> assertThat(coupure.code()).isEqualTo(EchangeEchoue.RESEAU));
    }

    @Test
    void doitNEtreAssembleQueSousLeProfilDeMesure() {
        // Act
        Profile profil = ConfigurationSimulationComptable.class.getAnnotation(Profile.class);

        // Assert
        assertThat(profil.value()).containsExactly("perf");
    }
}
