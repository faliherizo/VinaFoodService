package ca.vinaitsolution.vinafoodservice.integration.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.integration.application.port.PasserelleComptable;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.comptable.adaptateur.ConnecteurComptableSimuleAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.proprietes.ProprietesSimulationComptable;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Assemblage du serveur comptable simulé (VF-41, ADR 0169) : sous le profil de mesure, et sous aucun autre. */
class ConfigurationSimulationComptableTest {

    private final ApplicationContextRunner contexte = new ApplicationContextRunner()
            .withBean(HorlogeReglable.class, () -> new HorlogeReglable(EchangesFabrique.LE))
            .withBean(ProprietesSimulationComptable.class, () -> new ProprietesSimulationComptable(6, 4, 3, 2, Duration.ZERO))
            .withUserConfiguration(ConfigurationSimulationComptable.class);

    @Test
    void doitOffrirLaPasserelleSimuleeSousLeProfilDeMesureSeulement() {
        // Arrange
        Map<String, List<PasserelleComptable>> passerelles = new HashMap<>();
        Stream<String> profils = Stream.of("perf", "local", "production");

        // Act
        profils.forEach(profil -> contexte.withPropertyValues("spring.profiles.active=" + profil).run(assemble ->
                passerelles.put(profil, List.copyOf(assemble.getBeansOfType(PasserelleComptable.class).values()))));

        // Assert
        assertThat(passerelles.get("perf")).singleElement().isInstanceOf(ConnecteurComptableSimuleAdaptateur.class);
        assertThat(List.of(passerelles.get("local"), passerelles.get("production"))).containsOnly(List.of());
    }
}
