package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Adresse de base de l'API d'un fournisseur (OWASP API7, SSRF) : HTTPS seulement, un nom d'hôte (jamais une adresse IP littérale),
 * sans identifiants, requête ni fragment, au plus {@value #MAXIMUM} caractères. Le nom est en minuscules ; la liste des hôtes
 * autorisés du tenant décide ensuite s'il peut être appelé, et la résolution DNS est contrôlée à chaque appel.
 */
public record AdresseConnecteur(String valeur) {

    public static final int MAXIMUM = 255;
    public static final String INVALIDE = "integration.echanges.adresse-invalide";

    public AdresseConnecteur {
        if (valeur == null || valeur.length() > MAXIMUM) {
            throw invalide();
        }
        URI uri = analyser(valeur);
        if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getRawUserInfo() != null || uri.getRawQuery() != null
                || uri.getRawFragment() != null || estLitterale(uri.getHost())) {
            throw invalide();
        }
        valeur = valeur.endsWith("/") ? valeur.substring(0, valeur.length() - 1) : valeur;
    }

    public String hote() {
        return analyser(valeur).getHost().toLowerCase(Locale.ROOT);
    }

    private static URI analyser(String valeur) {
        try {
            return new URI(valeur);
        } catch (URISyntaxException illisible) {
            throw invalide();
        }
    }

    /** Une adresse IP littérale (IPv4 ou IPv6) contournerait la liste des hôtes et la vérification DNS. */
    private static boolean estLitterale(String hote) {
        return hote.startsWith("[") || hote.matches("[0-9.]+");
    }

    private static ValidationEchouee invalide() {
        return ValidationEchouee.surLeChamp("adresse", INVALIDE);
    }
}
