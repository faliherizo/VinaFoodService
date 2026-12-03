package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Adresse de l'annuaire de l'organisme (DV-4.3, EF-30, ADR 0045) : {@code ldaps://hôte[:port]} seulement. LDAP en clair
 * ({@code ldap://}, y compris avec StartTLS, que la plateforme n'emploie jamais) est refusé ; ni chemin, ni filtre, ni identifiants dans
 * l'adresse : la base de recherche et le compte de service ont leurs propres champs. Sans port écrit, 636.
 */
public record UrlAnnuaire(String hote, int port) {

    public static final String CHAMP = "url";
    public static final String NON_CHIFFREE = "identite.annuaire.url-non-chiffree";
    public static final String INVALIDE = "identite.annuaire.url-invalide";
    static final String SCHEMA = "ldaps";
    static final int PORT_PAR_DEFAUT = 636;
    static final int LONGUEUR_MAXIMALE = 300;

    public UrlAnnuaire {
        if (hote == null || hote.isBlank() || port < 1 || port > 65_535) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
    }

    /**
     * @throws ValidationEchouee {@value #NON_CHIFFREE} pour tout autre schéma que {@code ldaps}, {@value #INVALIDE} pour une adresse
     *                           illisible, trop longue ou porteuse d'un chemin, d'une requête ou d'identifiants
     */
    public static UrlAnnuaire lire(String texte) {
        if (texte == null || texte.isBlank() || texte.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
        URI uri = uri(texte.strip());
        if (uri.getScheme() == null || !SCHEMA.equals(uri.getScheme().toLowerCase(Locale.ROOT))) {
            throw ValidationEchouee.surLeChamp(CHAMP, NON_CHIFFREE);
        }
        if (!estNue(uri)) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
        return new UrlAnnuaire(uri.getHost(), uri.getPort() == -1 ? PORT_PAR_DEFAUT : uri.getPort());
    }

    /** Hôte seul (et port) : ni identifiants, ni chemin, ni requête, ni fragment. */
    private static boolean estNue(URI uri) {
        boolean sansChemin = uri.getPath() == null || uri.getPath().isEmpty() || "/".equals(uri.getPath());
        return uri.getHost() != null && uri.getUserInfo() == null && uri.getQuery() == null && uri.getFragment() == null && sansChemin;
    }

    private static URI uri(String texte) {
        try {
            return new URI(texte);
        } catch (URISyntaxException illisible) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
    }

    /** Forme normalisée, conservée et rendue. */
    public String texte() {
        return SCHEMA + "://" + hote + ":" + port;
    }
}
