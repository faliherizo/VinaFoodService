package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.support.CertificatsEssai;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.http.ClientHttpEchanges;
import org.apache.hc.client5.http.ssl.DefaultClientTlsStrategy;
import org.apache.hc.client5.http.ssl.TlsSocketStrategy;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Serveur fournisseur simulé (VF-28) : HTTPS du JDK sur l'hôte local, certificat d'essai, réponses programmées par chemin, requêtes
 * reçues consignées. Aucun appel réseau hors de la machine.
 */
public final class FournisseurSimule implements AutoCloseable {

    private static final CertificatsEssai.Identite AUTORITE = CertificatsEssai.autorite("Autorité fictive des fournisseurs");
    private static final char[] MOT_DE_PASSE = "essai".toCharArray();

    /** Réponse programmée : statut, corps et délai avant de répondre. */
    public record Reponse(int statut, String corps, Duration delai) {

        public static Reponse ok(String corps) {
            return new Reponse(200, corps, Duration.ZERO);
        }
    }

    /** Requête reçue : méthode, chemin, en-têtes utiles, corps et chaîne de requête brute (vide si absente). */
    public record Recue(String methode, String chemin, Map<String, String> entetes, String corps, String requete) {
    }

    private final HttpsServer serveur;
    private final Map<String, Reponse> reponses = new ConcurrentHashMap<>();
    private final Map<String, String> autorisations = new ConcurrentHashMap<>();
    private final List<Recue> recues = new CopyOnWriteArrayList<>();

    public FournisseurSimule() {
        try {
            SSLContext contexte = SSLContext.getInstance("TLS");
            KeyManagerFactory cles = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            cles.init(magasinServeur(), MOT_DE_PASSE);
            contexte.init(cles.getKeyManagers(), null, null);
            serveur = HttpsServer.create(new InetSocketAddress("localhost", 0), 0);
            serveur.setHttpsConfigurator(new HttpsConfigurator(contexte));
            serveur.createContext("/", this::repondre);
            serveur.start();
        } catch (IOException | GeneralSecurityException echec) {
            throw new IllegalStateException(echec);
        }
    }

    /** Stratégie TLS qui fait confiance à l'autorité d'essai seulement (le nom d'hôte reste vérifié). */
    public static TlsSocketStrategy tls() {
        try {
            KeyStore magasin = KeyStore.getInstance("PKCS12");
            magasin.load(null, null);
            magasin.setCertificateEntry("autorite", AUTORITE.certificat());
            TrustManagerFactory confiance = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            confiance.init(magasin);
            SSLContext contexte = SSLContext.getInstance("TLS");
            contexte.init(null, confiance.getTrustManagers(), null);
            return new DefaultClientTlsStrategy(contexte);
        } catch (IOException | GeneralSecurityException echec) {
            throw new IllegalStateException(echec);
        }
    }

    /** Client des échanges qui fait confiance à l'autorité d'essai, résolu par le DNS du système. */
    public static ClientHttpEchanges client(ClientHttpEchanges.Reglages reglages) {
        return new ClientHttpEchanges(reglages, InetAddress::getAllByName, tls());
    }

    public String adresse() {
        return "https://localhost:" + serveur.getAddress().getPort() + "/v1";
    }

    public void programmer(String chemin, Reponse reponse) {
        reponses.put("/v1" + chemin, reponse);
    }

    /** Le chemin n'accepte plus que cet en-tête {@code Authorization} ; tout autre reçoit 401 (rotation du secret, VF-61). */
    public void exiger(String chemin, String autorisation) {
        autorisations.put("/v1" + chemin, autorisation);
    }

    public List<Recue> recues() {
        return List.copyOf(recues);
    }

    @Override
    public void close() {
        serveur.stop(0);
    }

    private void repondre(HttpExchange echange) throws IOException {
        String corps = new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> entetes = new ConcurrentHashMap<>();
        List.of("Authorization", "Idempotency-key", "Content-type", "Host").forEach(nom -> {
            String valeur = echange.getRequestHeaders().getFirst(nom);
            if (valeur != null) {
                entetes.put(nom, valeur);
            }
        });
        recues.add(new Recue(echange.getRequestMethod(), echange.getRequestURI().getPath(), entetes, corps,
                Optional.ofNullable(echange.getRequestURI().getRawQuery()).orElse("")));
        String exigee = autorisations.get(echange.getRequestURI().getPath());
        Reponse reponse = exigee != null && !exigee.equals(entetes.get("Authorization")) ? new Reponse(401, "{}", Duration.ZERO)
                : reponses.getOrDefault(echange.getRequestURI().getPath(), new Reponse(404, "{}", Duration.ZERO));
        attendre(reponse.delai());
        byte[] octets = reponse.corps().getBytes(StandardCharsets.UTF_8);
        echange.getResponseHeaders().add("Content-Type", "application/json");
        echange.sendResponseHeaders(reponse.statut(), octets.length == 0 ? -1 : octets.length);
        try (OutputStream sortie = echange.getResponseBody()) {
            sortie.write(octets);
        } catch (IOException coupe) {
            throw new UncheckedIOException(coupe);
        }
    }

    private static void attendre(Duration delai) {
        try {
            Thread.sleep(delai.toMillis());
        } catch (InterruptedException interrompu) {
            Thread.currentThread().interrupt();
        }
    }

    private static KeyStore magasinServeur() throws IOException, GeneralSecurityException {
        CertificatsEssai.Identite serveur = CertificatsEssai.serveur(AUTORITE);
        KeyStore magasin = KeyStore.getInstance("PKCS12");
        magasin.load(null, null);
        magasin.setKeyEntry("serveur", serveur.cles().getPrivate(), MOT_DE_PASSE,
                new Certificate[]{serveur.certificat(), AUTORITE.certificat()});
        return magasin;
    }
}
