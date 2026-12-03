package ca.vinaitsolution.vinafoodservice.locataire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.DemandeDestruction;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.ApprobationParLeDemandeur;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.DestructionDejaExecutee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Attestation;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Effacement;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.MotifDestruction;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.DestructionFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.locataire.doublure.DestructionFabrique.APPROBATEUR;
import static ca.vinaitsolution.vinafoodservice.locataire.doublure.DestructionFabrique.DEMANDEUR;
import static ca.vinaitsolution.vinafoodservice.locataire.doublure.DestructionFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Règles de la destruction (MT-09 b) : motif, double validation (CA-2), exécution unique, attestation canonique. */
class DestructionDomaineTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.fromString("0f3c2b1a-0000-4000-8000-0000000000aa"));

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "court", "         court      "})
    void doitRefuserUnMotifAbsentOuTropCourt(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new MotifDestruction(texte));
    }

    @Test
    void doitRefuserUnMotifTropLong() {
        // Arrange
        String long_ = "m".repeat(501);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new MotifDestruction(long_));
    }

    @Test
    void doitRetirerLesEspacesDuMotif() {
        // Act
        MotifDestruction motif = new MotifDestruction("  Fin du contrat signé  ");

        // Assert
        assertThat(motif.texte()).isEqualTo("Fin du contrat signé");
    }

    @Test
    void doitRefuserLApprobationParLeDemandeur() {
        // Arrange
        DemandeDestruction demande = DestructionFabrique.demandee(LOCATAIRE);

        // Act & Assert
        assertThatExceptionOfType(ApprobationParLeDemandeur.class).isThrownBy(() -> demande.verifierApprobation(new Acteur(DEMANDEUR.sujet())));
    }

    @Test
    void doitRefuserUneSecondeExecution() {
        // Arrange
        DemandeDestruction demande = DestructionFabrique.demandee(LOCATAIRE);
        demande.attester(DestructionFabrique.attestation());

        // Act & Assert
        assertThatExceptionOfType(DestructionDejaExecutee.class).isThrownBy(() -> demande.verifierApprobation(APPROBATEUR));
    }

    @Test
    void doitProduireUnContenuCanoniqueOrdonne() {
        // Arrange
        DemandeDestruction demande = DestructionFabrique.demandee(LOCATAIRE);
        Effacement effacement = DestructionFabrique.attestation().effacement();

        // Act
        String contenu = demande.contenuCanonique(effacement);

        // Assert
        assertThat(contenu).isEqualTo(String.join("\n", "tenant=0f3c2b1a-0000-4000-8000-0000000000aa", "demandeur=operateur-a",
                "motif=Fin du contrat signé", "demandeeLe=2026-11-12T20:00:00Z", "approbateur=operateur-b", "executeeLe=2026-11-12T20:00:00Z",
                "sauvegardesExpirentLe=2026-12-17T20:00:00Z", "alerte.alerte=2", "patient.patient=3"));
        assertThat(effacement.total()).isEqualTo(5);
    }

    @Test
    void doitRefuserUneEmpreinteQuiNEstPasSha256() {
        // Arrange
        Effacement effacement = DestructionFabrique.attestation().effacement();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Attestation(effacement, "ABC"));
    }

    @Test
    void doitRefuserUneEmpreinteAbsente() {
        // Arrange
        Effacement effacement = DestructionFabrique.attestation().effacement();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Attestation(effacement, null));
    }

    @Test
    void doitRefuserUnEffacementIncomplet() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new Effacement(APPROBATEUR, MAINTENANT, Map.of(), null));
    }

    @Test
    void doitRefuserUneDemandeIncomplete() {
        // Arrange
        MotifDestruction motif = new MotifDestruction("Fin du contrat signé");

        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new DemandeDestruction.Demande(LOCATAIRE, DEMANDEUR, motif, null));
    }
}
