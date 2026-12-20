package ca.vinaitsolution.vinafoodservice.integration.infrastructure.http;

import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.FournisseurSimule;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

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
        return FournisseurSimule.client(new ClientHttpEchanges.Reglages(Duration.ofSeconds(1), Duration.ofSeconds(2), taille,
                reseauInterneAdmis));
    }

    /** Résolveur d'essai qui rend, appel après appel, les résultats donnés (le dernier ensuite) et compte les résolutions. */
    private static final class ResolveurSuccessif implements ClientHttpEchanges.Resolveur {

        private final List<InetAddress[]> resultats;
        private final AtomicInteger appels = new AtomicInteger();

        ResolveurSuccessif(InetAddress[]... resultats) {
            this.resultats = List.of(resultats);
        }

        @Override
        public InetAddress[] resoudre(String hote) {
            return resultats.get(Math.min(appels.getAndIncrement(), resultats.size() - 1));
        }
    }

    /** Ici, seul 10.0.0.0/8 est interne : la boucle locale du serveur simulé tient lieu d'adresse publique. */
    private static boolean dixSeulementInterne(InetAddress adresse) {
        return (adresse.getAddress()[0] & 0xff) == 10;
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
        ClientHttpEchanges client = new ClientHttpEchanges(reglages(false), hote -> {
            throw new UnknownHostException(hote);
        }, FournisseurSimule.tls());

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> client.appeler(URI.create("https://hote-inexistant.invalid/prix"),
                Map.of(), null)).extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.RESEAU);
    }

    @Test
    void doitRefuserUnHoteDontUneAdresseEstInterne() throws UnknownHostException {
        // Arrange
        InetAddress[] melangees = {InetAddress.getByName("93.184.216.34"), InetAddress.getByName("10.0.0.1")};
        ClientHttpEchanges client = new ClientHttpEchanges(reglages(false), hote -> melangees, FournisseurSimule.tls());

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> client.appeler(URI.create("https://fournisseur.example/prix"),
                Map.of(), null)).extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.ADRESSE_REFUSEE);
    }

    @Test
    void doitSeConnecterALAdresseControleeSansSuivreUneSecondeResolutionInterne() throws UnknownHostException {
        // Arrange
        // Réassociation DNS : le premier résultat est contrôlé et admis, le second pointerait vers le réseau interne.
        simule.programmer("/sante", FournisseurSimule.Reponse.ok("{}"));
        ResolveurSuccessif resolveur = new ResolveurSuccessif(new InetAddress[]{InetAddress.getByName("127.0.0.1")},
                new InetAddress[]{InetAddress.getByName("10.0.0.1")});
        ClientHttpEchanges client = new ClientHttpEchanges(reglages(false), resolveur, FournisseurSimule.tls(),
                ClientHttpEchangesTest::dixSeulementInterne);

        // Act
        ClientHttpEchanges.Reponse reponse = client.appeler(URI.create(simule.adresse() + "/sante"), Map.of(), null);

        // Assert

        // Une seule résolution : celle qui a été contrôlée est celle de la connexion.
        assertThat(List.of(reponse.estReussie(), resolveur.appels.get())).containsExactly(true, 1);
    }

    @Test
    void doitGarderLeNomDHotePourLeTlsEtLEnTeteHostEnSeConnectantALAdresse() throws UnknownHostException {
        // Arrange
        // L'adresse est imposée par la résolution ; le certificat d'essai n'est valable que pour le nom « localhost ».
        simule.programmer("/sante", FournisseurSimule.Reponse.ok("{}"));
        InetAddress[] boucle = {InetAddress.getByName("127.0.0.1")};
        ClientHttpEchanges client = new ClientHttpEchanges(reglages(false), hote -> boucle, FournisseurSimule.tls(),
                ClientHttpEchangesTest::dixSeulementInterne);
        URI adresse = URI.create(simule.adresse() + "/sante");

        // Act
        ClientHttpEchanges.Reponse reponse = client.appeler(adresse, Map.of(), null);

        // Assert
        assertThat(List.of(reponse.estReussie(), simule.recues().getFirst().entetes().get("Host")))
                .containsExactly(true, "localhost:" + adresse.getPort());
    }

    @Test
    void doitRefuserLaConnexionQuandLaSecondeResolutionSeraitLaSeuleInterne() throws UnknownHostException {
        // Arrange
        // À l'inverse, un nom qui se résout d'emblée vers le réseau interne est refusé avant toute connexion.
        ResolveurSuccessif resolveur = new ResolveurSuccessif(new InetAddress[]{InetAddress.getByName("10.0.0.1")});
        ClientHttpEchanges client = new ClientHttpEchanges(reglages(false), resolveur, FournisseurSimule.tls(),
                ClientHttpEchangesTest::dixSeulementInterne);

        // Act
        Throwable refus = catchThrowable(() -> client.appeler(URI.create(simule.adresse() + "/sante"), Map.of(), null));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(EchangeEchoue.class,
                echec -> assertThat(echec.code()).isEqualTo(EchangeEchoue.ADRESSE_REFUSEE));
        assertThat(simule.recues()).isEmpty();
    }

    @Test
    void doitRendreLeNomCanoniqueTelQuel() {
        // Arrange
        ClientHttpEchanges.ResolveurControle resolveur = new ClientHttpEchanges.ResolveurControle(hote -> new InetAddress[0],
                adresse -> false);

        // Act
        String canonique = resolveur.resolveCanonicalHostname("fournisseur.example");

        // Assert
        assertThat(canonique).isEqualTo("fournisseur.example");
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
        return new ClientHttpEchanges.Reglages(Duration.ofSeconds(1), Duration.ofSeconds(2), 1024, interneAdmis);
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
    void doitTraduireUnDelaiDeReponseDepasseEnDelai() {
        // Arrange
        simule.programmer("/lent", new FournisseurSimule.Reponse(200, "{}", Duration.ofMillis(1500)));
        ClientHttpEchanges client = FournisseurSimule.client(new ClientHttpEchanges.Reglages(Duration.ofSeconds(1), Duration.ofMillis(300),
                1024, true));
        URI adresse = URI.create(simule.adresse() + "/lent");

        // Act & Assert
        assertThatExceptionOfType(EchangeEchoue.class).isThrownBy(() -> client.appeler(adresse, Map.of(), null))
                .extracting(EchangeEchoue::code).isEqualTo(EchangeEchoue.DELAI);
    }

    @Test
    void doitRendreUneReponseSansCorps() throws Exception {
        // Arrange
        simule.programmer("/vide", new FournisseurSimule.Reponse(204, "", Duration.ZERO));
        URI adresse = URI.create(simule.adresse() + "/vide");
        ClientHttpEchanges client = client(true, 1024);

        // Act
        ClientHttpEchanges.Reponse reponse = client.appeler(adresse, Map.of(), null);

        // Assert
        assertThat(List.of(reponse.statut(), reponse.corps().length)).containsExactly(204, 0);
    }
}
