package ca.vinaitsolution.vinafoodservice.identite.infrastructure.interception.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ExportDonnees;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Consignation d'un export réussi (ADR 0196) : l'entrée nomme le sujet ; un journal en échec ne transforme pas l'export en erreur. */
@ExtendWith(OutputCaptureExtension.class)
class InterceptionExportsAdaptateurTest {

    private static final String SUJET = "sujet-confidentiel-export";
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @ExportDonnees("essai.export")
    private static void routeDExport() {
        // Porte seulement l'annotation lue par les essais.
    }

    private static ExportDonnees export() throws NoSuchMethodException {
        return InterceptionExportsAdaptateurTest.class.getDeclaredMethod("routeDExport").getAnnotation(ExportDonnees.class);
    }

    @Test
    void doitConsignerLExportAvecLeSujetDuJeton() throws Exception {
        // Arrange
        List<EvenementAcces> consignes = new ArrayList<>();
        InterceptionExportsAdaptateur interception = new InterceptionExportsAdaptateur(() -> locataire, () -> new Acteur(SUJET), consignes::add);

        // Act
        interception.consigner(export());

        // Assert
        assertThat(consignes).singleElement().satisfies(entree -> {
            assertThat(entree.nature()).isEqualTo(EvenementAcces.Nature.EXPORT_DONNEES);
            assertThat(entree.sujet()).hasValueSatisfying(sujet -> assertThat(sujet.valeur()).isEqualTo(SUJET));
        });
    }

    @Test
    void doitRemettreLExportSansNommerLeSujetQuandLeJournalEchoue(CapturedOutput sortie) throws Exception {
        // Arrange
        InterceptionExportsAdaptateur interception = new InterceptionExportsAdaptateur(() -> locataire, () -> new Acteur(SUJET), evenement -> {
            throw new IllegalStateException(SUJET);
        });
        ExportDonnees export = export();

        // Act
        Throwable echec = catchThrowable(() -> interception.consigner(export));

        // Assert
        assertThat(echec).isNull();
        assertThat(sortie.getOut()).contains("Export essai.export remis sans consignation au journal des accès : tenant " + locataire.valeur()
                + " (IllegalStateException)").doesNotContain(SUJET);
    }
}
