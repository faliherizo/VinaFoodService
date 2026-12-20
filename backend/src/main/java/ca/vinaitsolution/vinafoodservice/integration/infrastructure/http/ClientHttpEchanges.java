package ca.vinaitsolution.vinafoodservice.integration.infrastructure.http;

import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import org.apache.hc.client5.http.DnsResolver;
import org.apache.hc.client5.http.classic.methods.HttpUriRequestBase;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.DefaultClientTlsStrategy;
import org.apache.hc.client5.http.ssl.TlsSocketStrategy;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.entity.ByteArrayEntity;
import org.apache.hc.core5.util.Timeout;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.function.Predicate;

/**
 * Client HTTP des échanges sortants (OWASP API7 et API10 ; ADR 0157 et 0181) : HTTPS, aucune redirection suivie, délais de connexion et
 * de réponse bornés, réponse lue jusqu'à une taille maximale. Le nom est résolu <strong>une seule fois par connexion</strong>, par le
 * résolveur que le client de connexion consulte : chaque adresse obtenue est contrôlée (aucune adresse interne, sauf réseau interne admis,
 * en essai) et la connexion se fait à ces adresses-là seulement ; le nom d'hôte reste celui du TLS (SNI, certificat) et de l'en-tête
 * {@code Host}. Un second résultat de résolution n'est donc jamais suivi (réassociation DNS). Chaque échec devient un
 * {@link EchangeEchoue} au code stable ; aucun contenu n'est journalisé.
 */
public class ClientHttpEchanges implements AutoCloseable {

    private final CloseableHttpClient client;
    private final Reglages reglages;

    /** Délais de connexion et de réponse, taille maximale et réseau interne admis. */
    public record Reglages(Duration delaiConnexion, Duration delaiReponse, int tailleReponse, boolean reseauInterneAdmis) {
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

    /** Production : DNS du système, magasin de confiance du JDK, adresses internes refusées. */
    public ClientHttpEchanges(Reglages reglages) {
        this(reglages, InetAddress::getAllByName, DefaultClientTlsStrategy.createDefault());
    }

    public ClientHttpEchanges(Reglages reglages, Resolveur resolveur, TlsSocketStrategy tls) {
        this(reglages, resolveur, tls, ClientHttpEchanges::estInterne);
    }

    /** Classement des adresses injecté : en essai, une adresse de boucle locale peut tenir lieu d'adresse publique. */
    ClientHttpEchanges(Reglages reglages, Resolveur resolveur, TlsSocketStrategy tls, Predicate<InetAddress> interne) {
        this.reglages = reglages;
        Timeout connexion = Timeout.of(reglages.delaiConnexion());
        this.client = HttpClients.custom().setConnectionManager(PoolingHttpClientConnectionManagerBuilder.create()
                        .setDnsResolver(new ResolveurControle(resolveur, reglages.reseauInterneAdmis() ? adresse -> false : interne))
                        .setTlsSocketStrategy(tls)
                        .setDefaultConnectionConfig(ConnectionConfig.custom().setConnectTimeout(connexion)
                                .setSocketTimeout(Timeout.of(reglages.delaiReponse())).build()).build())
                .setDefaultRequestConfig(RequestConfig.custom().setResponseTimeout(Timeout.of(reglages.delaiReponse())).build())
                .disableRedirectHandling().disableAutomaticRetries().disableCookieManagement().disableAuthCaching().build();
    }

    public Reponse appeler(URI adresse, Map<String, String> entetes, byte[] corps) {
        if (!"https".equals(adresse.getScheme()) && !reglages.reseauInterneAdmis()) {
            throw new EchangeEchoue(EchangeEchoue.ADRESSE_REFUSEE);
        }
        HttpUriRequestBase requete = new HttpUriRequestBase(corps == null ? "GET" : "POST", adresse);
        entetes.forEach(requete::setHeader);
        if (corps != null) {
            requete.setEntity(new ByteArrayEntity(corps, null));
        }
        try {
            return client.execute(requete, this::lire);
        } catch (AdresseInterne refusee) {
            throw new EchangeEchoue(EchangeEchoue.ADRESSE_REFUSEE);
        } catch (SocketTimeoutException depasse) {
            throw new EchangeEchoue(EchangeEchoue.DELAI);
        } catch (IOException | CancellationException reseau) {
            // Une attente de connexion interrompue est annulée par le pool (le drapeau d'interruption reste posé).
            throw new EchangeEchoue(EchangeEchoue.RESEAU);
        }
    }

    private Reponse lire(ClassicHttpResponse reponse) throws IOException {
        HttpEntity entite = reponse.getEntity();
        if (entite == null) {
            return new Reponse(reponse.getCode(), new byte[0]);
        }
        try (InputStream flux = entite.getContent()) {
            byte[] lu = flux.readNBytes(reglages.tailleReponse() + 1);
            if (lu.length > reglages.tailleReponse()) {
                throw new EchangeEchoue(EchangeEchoue.REPONSE_ILLISIBLE);
            }
            return new Reponse(reponse.getCode(), lu);
        }
    }

    @Override
    public void close() throws IOException {
        client.close();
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

    /** Refus d'une adresse interne au moment de la résolution ; traduit en {@link EchangeEchoue#ADRESSE_REFUSEE}. */
    static final class AdresseInterne extends UnknownHostException {

        private static final long serialVersionUID = 1L;

        AdresseInterne(String hote) {
            super(hote);
        }
    }

    /**
     * Seul résolveur que consulte le gestionnaire de connexions : il résout le nom, refuse l'ensemble s'il contient une adresse interne,
     * et rend les adresses contrôlées, auxquelles la connexion se fait — le contrôle et la connexion portent sur la même résolution.
     */
    record ResolveurControle(Resolveur resolveur, Predicate<InetAddress> interne) implements DnsResolver {

        @Override
        public InetAddress[] resolve(String hote) throws UnknownHostException {
            InetAddress[] adresses = resolveur.resoudre(hote);
            for (InetAddress adresse : adresses) {
                if (interne.test(adresse)) {
                    throw new AdresseInterne(hote);
                }
            }
            return adresses;
        }

        @Override
        public String resolveCanonicalHostname(String hote) {
            return hote;
        }
    }
}
