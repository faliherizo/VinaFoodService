package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import com.nimbusds.jose.util.DefaultResourceRetriever;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URL;

/**
 * Garde contre la SSRF (ADR 0036) : l'adresse des clés est saisie par l'éditeur mais appelée par le serveur. Le nom est résolu à
 * l'appel et toute adresse interne est refusée, aucune redirection n'est suivie, durées et taille sont bornées.
 */
public class AccesReseauFournisseur extends DefaultResourceRetriever {

    private static final int CONNEXION_MS = 2_000;
    private static final int LECTURE_MS = 3_000;
    private static final int TAILLE_MAXIMALE = 64 * 1024;

    private final boolean estReseauInterneAdmis;

    public AccesReseauFournisseur(boolean estReseauInterneAdmis) {
        super(CONNEXION_MS, LECTURE_MS, TAILLE_MAXIMALE);
        this.estReseauInterneAdmis = estReseauInterneAdmis;
    }

    @Override
    protected HttpURLConnection openHTTPConnection(URL adresse) throws IOException {
        if (!estReseauInterneAdmis) {
            verifier(adresse);
        }
        HttpURLConnection connexion = super.openHTTPConnection(adresse);
        connexion.setInstanceFollowRedirects(false);
        return connexion;
    }

    private static void verifier(URL adresse) throws IOException {
        if (!"https".equals(adresse.getProtocol())) {
            throw new IOException("HTTPS exigé");
        }
        for (InetAddress cible : InetAddress.getAllByName(adresse.getHost())) {
            if (estInterne(cible)) {
                throw new IOException("Adresse interne refusée");
            }
        }
    }

    static boolean estInterne(InetAddress cible) {
        return cible.isLoopbackAddress() || cible.isSiteLocalAddress() || cible.isLinkLocalAddress() || cible.isAnyLocalAddress()
                || cible.isMulticastAddress() || estPlageReservee(cible.getAddress());
    }

    /** Ce que {@link InetAddress} ne classe pas : adresses IPv6 locales (fc00::/7), réseau d'opérateur (100.64/10), 0/8, 240/4. */
    private static boolean estPlageReservee(byte[] octets) {
        int premier = octets[0] & 0xff;
        if (octets.length > 4) {
            return (premier & 0xfe) == 0xfc;
        }
        return premier == 0 || premier >= 240 || premier == 100 && (octets[1] & 0xc0) == 64;
    }
}
