package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URI;
import java.net.URL;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Garde SSRF des adresses appelées par le serveur (ADR 0036). */
class AccesReseauFournisseurTest {

    @ParameterizedTest
    @CsvSource({"127.0.0.1,true", "10.1.2.3,true", "172.16.0.1,true", "192.168.1.1,true", "169.254.169.254,true", "0.0.0.0,true",
        "0.1.2.3,true", "100.64.0.1,true", "100.128.0.1,false", "99.64.0.1,false", "224.0.0.1,true", "240.0.0.1,true",
        "255.255.255.255,true", "8.8.8.8,false", "::1,true", "fe80::1,true", "fd00::1,true", "fc00::1,true",
        "2606:4700::1111,false", "::ffff:127.0.0.1,true"})
    void doitReconnaitreUneAdresseInterne(String adresse, boolean estInterne) throws IOException {
        // Act
        boolean resultat = AccesReseauFournisseur.estInterne(InetAddress.getByName(adresse));

        // Assert
        assertThat(resultat).isEqualTo(estInterne);
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://8.8.8.8/cles", "https://127.0.0.1/cles", "https://localhost/cles", "https://[::1]/cles"})
    void doitRefuserSansOuvrirDeConnexion(String adresse) throws IOException {
        // Arrange
        URL cible = URI.create(adresse).toURL();
        AccesReseauFournisseur reseau = new AccesReseauFournisseur(false);

        // Act & Assert
        assertThatExceptionOfType(IOException.class).isThrownBy(() -> reseau.openHTTPConnection(cible));
    }

    @Test
    void doitPreparerUneConnexionSansRedirection() throws IOException {
        // Arrange
        URL cible = URI.create("https://8.8.8.8/cles").toURL();

        // Act
        HttpURLConnection connexion = new AccesReseauFournisseur(false).openHTTPConnection(cible);

        // Assert
        assertThat(connexion.getInstanceFollowRedirects()).isFalse();
    }
}
