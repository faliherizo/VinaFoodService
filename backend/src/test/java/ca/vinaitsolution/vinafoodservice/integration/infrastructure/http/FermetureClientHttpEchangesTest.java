package ca.vinaitsolution.vinafoodservice.integration.infrastructure.http;

import ca.vinaitsolution.vinafoodservice.integration.infrastructure.FournisseurSimule;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Fermeture du client HTTP des échanges (VF-28) : ses connexions sont rendues, et plus aucun appel ne part. */
class FermetureClientHttpEchangesTest {

    private final FournisseurSimule simule = new FournisseurSimule();

    @AfterEach
    void arreter() {
        simule.close();
    }

    @Test
    void doitNePlusRienEnvoyerUneFoisFerme() throws IOException {
        // Arrange
        simule.programmer("/sante", FournisseurSimule.Reponse.ok("{}"));
        URI adresse = URI.create(simule.adresse() + "/sante");
        ClientHttpEchanges client = FournisseurSimule.client(new ClientHttpEchanges.Reglages(Duration.ofSeconds(1), Duration.ofSeconds(2),
                1024, true));
        client.appeler(adresse, Map.of(), null);

        // Act
        client.close();

        // Assert
        assertThat(catchThrowable(() -> client.appeler(adresse, Map.of(), null))).isInstanceOf(IllegalStateException.class);
        assertThat(simule.recues()).hasSize(1);
    }
}
