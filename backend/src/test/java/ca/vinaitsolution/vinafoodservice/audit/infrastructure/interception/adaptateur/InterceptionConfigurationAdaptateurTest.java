package ca.vinaitsolution.vinafoodservice.audit.infrastructure.interception.adaptateur;

import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/**
 * Exécution de la commande interceptée (ADR 0013) : une exception non vérifiée passe telle quelle, une vérifiée est enveloppée ; le
 * contenu journalisé n'emporte jamais un binaire, seulement sa taille.
 */
class InterceptionConfigurationAdaptateurTest {

    private static ProceedingJoinPoint levant(Throwable exception) {
        return (ProceedingJoinPoint) Proxy.newProxyInstance(ProceedingJoinPoint.class.getClassLoader(),
                new Class<?>[] {ProceedingJoinPoint.class}, (proxy, methode, arguments) -> {
                    throw exception;
                });
    }

    @Test
    void doitEnvelopperUneExceptionVerifieeInattendue() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> InterceptionConfigurationAdaptateur.poursuivre(levant(new IOException("disque"))))
                .withCauseInstanceOf(IOException.class);
    }

    @Test
    void doitLaisserPasserUneErreurDuGestionnaire() {
        // Act & Assert
        assertThatExceptionOfType(StackOverflowError.class).isThrownBy(() -> InterceptionConfigurationAdaptateur.poursuivre(
                levant(new StackOverflowError())));
    }

    @Test
    void doitJournaliserLaSeuleTailleDUnBinaire() {
        // Arrange
        var commande = JsonMapper.builder().build().valueToTree(Map.of("texteRemplacement", "Sauté dressé", "octets", new byte[]{1, 2, 3}));

        // Act
        var contenu = InterceptionConfigurationAdaptateur.contenu(commande);

        // Assert
        assertThat(contenu).containsExactly(Map.entry("octets", "3 octets"), Map.entry("texteRemplacement", "Sauté dressé"));
    }

    /** Un enregistrement porteur d'un binaire, comme la commande d'ajout d'une photographie. */
    record Depot(String texteRemplacement, byte[] octets) {
    }

    @Test
    void doitJournaliserLaSeuleTailleDuBinaireDUnEnregistrement() {
        // Arrange
        var commande = JsonMapper.builder().build().valueToTree(new Depot("Sauté dressé", new byte[]{1, 2, 3, 4}));

        // Act
        var contenu = InterceptionConfigurationAdaptateur.contenu(commande);

        // Assert
        assertThat(contenu).containsExactly(Map.entry("octets", "4 octets"), Map.entry("texteRemplacement", "Sauté dressé"));
    }

    @Test
    void doitJournaliserLaSeuleTailleDUnNoeudBinaire() {
        // Arrange
        ObjectNode commande = JsonNodeFactory.instance.objectNode().put("photo", new byte[]{1, 2});

        // Act
        var contenu = InterceptionConfigurationAdaptateur.contenu(commande);

        // Assert
        assertThat(contenu).containsExactly(Map.entry("photo", "2 octets"));
    }

    @Test
    void doitJournaliserLeTexteDUnObjetEmbarqueQuiNEstPasBinaire() {
        // Arrange
        ObjectNode commande = JsonNodeFactory.instance.objectNode().putPOJO("libelle", "Sauté dressé");

        // Act
        var contenu = InterceptionConfigurationAdaptateur.contenu(commande);

        // Assert
        assertThat(contenu).containsExactly(Map.entry("libelle", "Sauté dressé"));
    }
}
