package ca.vinaitsolution.vinafoodservice.integration.infrastructure.http;

import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.FournisseurSimule;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetAddress;
import java.net.http.HttpClient;
import java.net.URI;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Client HTTP des échanges (VF-28, OWASP API7) : adresses internes refusées (boucle locale, réseaux privés, liens locaux, plages
 * réservées), https exigé, réponse bornée, aucune redirection suivie, erreurs réseau traduites en codes stables.
 */
class ClientHttpEchangesTest {

    private final FournisseurSimule simule = new FournisseurSimule();

    @AfterEach
    void arreter() {
        simule.close();
    }

    private ClientHttpEchanges client(boolean reseauInterneAdmis, int taille) {
        return new ClientHttpEchanges(FournisseurSimule.client(Duration.ofSeconds(1)), new ClientHttpEchanges.Reglages(Duration.ofSeconds(2),
                taille, reseauInterneAdmis));
    }

    @ParameterizedTest
    @ValueSource(strings = {"127.0.0.1", "10.1.2.3", "172.16.0.1", "192.168.1.1", "169.254.169.254", "100.64.0.1", "0.0.0.0", "240.0.0.1",
            "224.0.0.1", "::1", "fe80::1", "fd00::1", "fc00::1"})
    void doitClasserInterneUneAdresseNonPublique(String adresse) throws UnknownHostException {
        // Arrange
        InetAddress cible = InetAddress.getByName(adresse);

        // Act
        boolean interne = ClientHttpEchanges.estInterne(cible);

        // Assert
        assertThat(interne).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"8.8.8.8", "100.128.0.1", "169.200.1.1", "2001:4860:4860::8888"})
    void doitClasserPubliqueUneAdressePublique(String adresse) throws UnknownHostException {
        // Arrange
        InetAddress cible = InetAddress.getByName(adresse);

        // Act
        boolean interne = ClientHttpEchanges.estInterne(cible);

        // Assert
        assertThat(interne).isFalse();
    }

    @Test
    void doitRefuserUnHoteQuiSeResoutEnBoucleLocale() {
        // Arrange
        ClientHttpEchanges client = client(false, 1024);
        URI adresse = URI.create(simule.adresse() + "/sante");

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> client.appeler(adresse, Map.of(), null))
                .extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.ADRESSE_REFUSEE);
    }

    @Test
    void doitRefuserUneAdresseHttpEnProduction() {
        // Arrange
        ClientHttpEchanges client = client(false, 1024);

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> client.appeler(URI.create("http://fournisseur.example/prix"),
                Map.of(), null)).extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.ADRESSE_REFUSEE);
    }

    @Test
    void doitTraduireUnHoteIntrouvableEnErreurReseau() {
        // Arrange
        ClientHttpEchanges client = new ClientHttpEchanges(FournisseurSimule.client(Duration.ofSeconds(1)), reglages(false), hote -> {
            throw new UnknownHostException(hote);
        });

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> client.appeler(URI.create("https://hote-inexistant.invalid/prix"),
                Map.of(), null)).extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.RESEAU);
    }

    @Test
    void doitAppelerUnHoteDontToutesLesAdressesSontPubliques() throws UnknownHostException {
        // Arrange
        simule.programmer("/sante", FournisseurSimule.Reponse.ok("{}"));
        InetAddress[] publiques = {InetAddress.getByName("93.184.216.34"), InetAddress.getByName("2606:2800:220:1::1")};
        ClientHttpEchanges client = new ClientHttpEchanges(FournisseurSimule.client(Duration.ofSeconds(1)), reglages(false),
                hote -> publiques);

        // Act
        ClientHttpEchanges.Reponse reponse = client.appeler(URI.create(simule.adresse() + "/sante"), Map.of(), null);

        // Assert
        assertThat(reponse.estReussie()).isTrue();
    }

    @Test
    void doitAdmettreHttpSurLeReseauInterneEnEssai() {
        // Arrange
        ClientHttpEchanges client = client(true, 1024);

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> client.appeler(URI.create("http://localhost:1/prix"), Map.of(),
                null)).extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.RESEAU);
    }

    @Test
    void doitTenirPourEchoueUnStatutInformatif() {
        // Act
        boolean reussie = new ClientHttpEchanges.Reponse(199, new byte[0]).estReussie();

        // Assert
        assertThat(reussie).isFalse();
    }

    private static ClientHttpEchanges.Reglages reglages(boolean interneAdmis) {
        return new ClientHttpEchanges.Reglages(Duration.ofSeconds(2), 1024, interneAdmis);
    }

    @Test
    void doitRefuserUneReponseTropLongue() {
        // Arrange
        simule.programmer("/prix", FournisseurSimule.Reponse.ok("x".repeat(2048)));
        ClientHttpEchanges client = client(true, 1024);
        URI adresse = URI.create(simule.adresse() + "/prix");

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> client.appeler(adresse, Map.of(), null))
                .extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.REPONSE_ILLISIBLE);
    }

    @Test
    void doitRendreLaRedirectionSansLaSuivre() {
        // Arrange
        simule.programmer("/prix", new FournisseurSimule.Reponse(302, "{}", Duration.ZERO));

        // Act
        ClientHttpEchanges.Reponse reponse = client(true, 1024).appeler(URI.create(simule.adresse() + "/prix"), Map.of("Accept",
                "application/json"), "{}".getBytes());

        // Assert
        assertThat(List.of(reponse.statut(), reponse.estReussie(), simule.recues().getFirst().methode()))
                .containsExactly(302, false, "POST");
    }

    @Test
    void doitTraduireUneConnexionRefuseeEnErreurReseau() {
        // Arrange
        ClientHttpEchanges client = client(true, 1024);
        URI adresse = URI.create("https://localhost:1/prix");

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> client.appeler(adresse, Map.of(), null))
                .extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.RESEAU);
    }

    @Test
    void doitTraduireUneInterruptionEnErreurReseauEtGarderLeDrapeau() {
        // Arrange
        simule.programmer("/lent", new FournisseurSimule.Reponse(200, "{}", Duration.ofMillis(500)));
        ClientHttpEchanges client = client(true, 1024);
        URI adresse = URI.create(simule.adresse() + "/lent");
        Thread.currentThread().interrupt();

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> client.appeler(adresse, Map.of(), null))
                .satisfies(echec -> assertThat(List.of(echec.code(), Thread.interrupted()))
                        .containsExactly(EchangeEchoue.RESEAU, true));
    }

    @Test
    void doitConstruireUnClientSansRedirection() {
        // Act
        HttpClient construit = ClientHttpEchanges.client(Duration.ofSeconds(3));

        // Assert
        assertThat(construit.followRedirects()).isEqualTo(HttpClient.Redirect.NEVER);
    }
}
