package ca.vinaitsolution.vinafoodservice.pilotage.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.DebitDepasse;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.AvisAlerteLu;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.FluxAvisSature;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Lecture d'un avis publiée et refus d'un flux de trop (VF-77, ADR 0194). */
class FluxAvisDomaineTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());

    @Test
    void doitNommerLeTenantEtLeDestinataireDeLaLecture() {
        // Act
        AvisAlerteLu lu = new AvisAlerteLu(LOCATAIRE, "chef");

        // Assert
        assertThat(lu.locataire()).isEqualTo(LOCATAIRE);
        assertThat(lu.destinataire()).isEqualTo("chef");
    }

    @Test
    void doitExigerLeTenantDeLaLecture() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new AvisAlerteLu(null, "chef"));
    }

    @Test
    void doitExigerLeDestinataireDeLaLecture() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new AvisAlerteLu(LOCATAIRE, null));
    }

    @Test
    void doitRefuserUnFluxDeTropParUnDebitDepasseRepriseDansUneMinute() {
        // Act
        FluxAvisSature sature = new FluxAvisSature();

        // Assert
        assertThat(sature).isInstanceOf(DebitDepasse.class);
        assertThat(sature.code()).isEqualTo("pilotage.avis.flux-sature");
        assertThat(sature.secondesAvantReprise()).isEqualTo(60);
    }
}
