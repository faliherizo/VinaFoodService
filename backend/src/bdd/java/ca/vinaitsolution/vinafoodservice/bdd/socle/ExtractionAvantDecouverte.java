package ca.vinaitsolution.vinafoodservice.bdd.socle;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

import java.nio.file.Path;

/**
 * Extrait les scénarios Markdown à l'ouverture de la session JUnit, avant que Cucumber ne découvre les fonctionnalités : aucun plugin
 * de construction supplémentaire, et un scénario modifié est rejoué tel qu'écrit.
 */
public class ExtractionAvantDecouverte implements LauncherSessionListener {

    public static final Path SCENARIOS = Path.of("src", "bdd", "scenarios");
    public static final Path FONCTIONNALITES = Path.of("target", "bdd", "fonctionnalites");

    @Override
    public void launcherSessionOpened(LauncherSession session) {
        if (SCENARIOS.toFile().isDirectory()) {
            ExtractionScenarios.extraire(SCENARIOS, FONCTIONNALITES);
        }
    }
}
