package ca.vinaitsolution.vinafoodservice.integration.infrastructure.http;

import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Map;

/**
 * Client HTTP des échanges sortants (OWASP API7 et API10 ; ADR 0157) : HTTPS, aucune redirection suivie, délais de connexion et de
 * réponse bornés, réponse lue jusqu'à une taille maximale ; le nom est résolu avant l'appel et toute adresse interne est refusée (sauf
 * réseau interne admis, en essai). Chaque échec devient un {@link EchangeEchoue} au code stable ; aucun contenu n'est journalisé.
 */
public class ClientHttpEchanges {

    private final HttpClient client;
    private final Reglages reglages;
    private final Resolveur resolveur;

    /** Délai de réponse, taille maximale et réseau interne admis. */
    public record Reglages(Duration delaiReponse, int tailleReponse, boolean reseauInterneAdmis) {
    }

    /** Statut et corps (au plus la taille maximale) d'une réponse. */
    public record Reponse(int statut, byte[] corps) {

        public boolean estReussie() {
            return statut >= 200 && statut < 300;
        }
    }

    /** Résolution d'un nom en adresses : le DNS du système en production, une doublure en essai (aucun appel réseau réel). */
    @FunctionalInterface
    public interface Resolveur {

        InetAddress[] resoudre(String hote) throws UnknownHostException;
    }

    public ClientHttpEchanges(HttpClient client, Reglages reglages) {
        this(client, reglages, InetAddress::getAllByName);
    }

    public ClientHttpEchanges(HttpClient client, Reglages reglages, Resolveur resolveur) {
        this.client = client;
        this.reglages = reglages;
        this.resolveur = resolveur;
    }

    public static HttpClient client(Duration delaiConnexion) {
        return HttpClient.newBuilder().connectTimeout(delaiConnexion).followRedirects(HttpClient.Redirect.NEVER)
                .version(HttpClient.Version.HTTP_1_1).build();
    }

    public Reponse appeler(URI adresse, Map<String, String> entetes, byte[] corps) {
        verifier(adresse);
        HttpRequest.Builder requete = HttpRequest.newBuilder(adresse).timeout(reglages.delaiReponse());
        entetes.forEach(requete::header);
        requete.method(corps == null ? "GET" : "POST", corps == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofByteArray(corps));
        try {
            HttpResponse<InputStream> reponse = client.send(requete.build(), HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream flux = reponse.body()) {
                byte[] lu = flux.readNBytes(reglages.tailleReponse() + 1);
                if (lu.length > reglages.tailleReponse()) {
                    throw new EchangeEchoue(EchangeEchoue.REPONSE_ILLISIBLE);
                }
                return new Reponse(reponse.statusCode(), lu);
            }
        } catch (HttpTimeoutException depasse) {
            throw new EchangeEchoue(EchangeEchoue.DELAI);
        } catch (IOException reseau) {
            throw new EchangeEchoue(EchangeEchoue.RESEAU);
        } catch (InterruptedException interrompu) {
            Thread.currentThread().interrupt();
            throw new EchangeEchoue(EchangeEchoue.RESEAU);
        }
    }

    private void verifier(URI adresse) {
        if (!"https".equals(adresse.getScheme()) && !reglages.reseauInterneAdmis()) {
            throw new EchangeEchoue(EchangeEchoue.ADRESSE_REFUSEE);
        }
        if (reglages.reseauInterneAdmis()) {
            return;
        }
        try {
            for (InetAddress cible : resolveur.resoudre(adresse.getHost())) {
                if (estInterne(cible)) {
                    throw new EchangeEchoue(EchangeEchoue.ADRESSE_REFUSEE);
                }
            }
        } catch (UnknownHostException inconnu) {
            throw new EchangeEchoue(EchangeEchoue.RESEAU);
        }
    }

    /** Boucle locale, réseaux privés, liens locaux, multidiffusion, et ce qu'{@link InetAddress} ne classe pas (fc00::/7, 100.64/10…). */
    static boolean estInterne(InetAddress cible) {
        return cible.isLoopbackAddress() || cible.isSiteLocalAddress() || cible.isLinkLocalAddress() || cible.isAnyLocalAddress()
                || cible.isMulticastAddress() || estReservee(cible.getAddress());
    }

    private static boolean estReservee(byte[] octets) {
        int premier = octets[0] & 0xff;
        if (octets.length > 4) {
            return (premier & 0xfe) == 0xfc;
        }
        int second = octets[1] & 0xff;
        return premier == 0 || premier >= 240 || premier == 100 && (second & 0xc0) == 64 || premier == 169 && second == 254;
    }
}
