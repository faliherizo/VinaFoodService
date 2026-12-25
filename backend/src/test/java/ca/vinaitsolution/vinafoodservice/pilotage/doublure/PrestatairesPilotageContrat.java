package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PrestatairesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AffectationPilotageVue;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port {@link PrestatairesPilotage}, exécuté contre la doublure mémoire et contre PostgreSQL (LSP, VF-98) : affectations
 * datées des prestataires qui croisent l'intervalle demandé (fin exclue), triées par site puis par début ; un autre tenant n'en voit
 * aucune.
 */
public interface PrestatairesPilotageContrat {

    LocalDate PREMIER_OCTOBRE = LocalDate.of(2026, 10, 1);
    LocalDate FIN_OCTOBRE = LocalDate.of(2026, 10, 31);

    PrestatairesPilotage prestataires();

    /** Un tenant neuf, sans affectation. */
    LocataireId tenant();

    /** Affecte le prestataire nommé au site, du début à la fin exclue. */
    void affecter(LocataireId locataire, AffectationPilotageVue affectation);

    @Test
    default void doitRendreLesAffectationsQuiCroisentLIntervalleTrieesParDebut() {
        // Arrange
        LocataireId locataire = tenant();
        UUID camp = UUID.randomUUID();
        AffectationPilotageVue avant = new AffectationPilotageVue(camp, UUID.randomUUID(), "Aurore traiteur",
                LocalDate.of(2026, 1, 1), Optional.of(PREMIER_OCTOBRE));
        AffectationPilotageVue debutDuMois = new AffectationPilotageVue(camp, UUID.randomUUID(), "Services Boréal", PREMIER_OCTOBRE,
                Optional.of(PREMIER_OCTOBRE.plusDays(15)));
        AffectationPilotageVue ouverte = new AffectationPilotageVue(camp, UUID.randomUUID(), "Nordique", PREMIER_OCTOBRE.plusDays(15),
                Optional.empty());
        affecter(locataire, ouverte);
        affecter(locataire, avant);
        affecter(locataire, debutDuMois);
        affecter(locataire, new AffectationPilotageVue(UUID.randomUUID(), UUID.randomUUID(), "Relève du nord",
                FIN_OCTOBRE.plusDays(1), Optional.empty()));

        // Act
        List<AffectationPilotageVue> lues = prestataires().affectations(locataire, PREMIER_OCTOBRE, FIN_OCTOBRE);

        // Assert
        assertThat(lues).containsExactly(debutDuMois, ouverte);
    }

    @Test
    default void doitNeRienRendreAUnAutreTenant() {
        // Arrange
        affecter(tenant(), new AffectationPilotageVue(UUID.randomUUID(), UUID.randomUUID(), "Services Boréal", PREMIER_OCTOBRE,
                Optional.empty()));

        // Act
        List<AffectationPilotageVue> lues = prestataires().affectations(tenant(), PREMIER_OCTOBRE, FIN_OCTOBRE);

        // Assert
        assertThat(lues).isEmpty();
    }
}
