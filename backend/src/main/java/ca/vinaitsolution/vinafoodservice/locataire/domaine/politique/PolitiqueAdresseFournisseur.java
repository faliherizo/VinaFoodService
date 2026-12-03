package ca.vinaitsolution.vinafoodservice.locataire.domaine.politique;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Adresses d'un fournisseur d'identité (ADR 0036) : HTTPS, sans compte ni fragment, hôte public nommé. Le serveur les appelle : une
 * adresse interne ouvrirait la SSRF. Le réseau interne n'est admis qu'en développement (bac à sable local).
 */
public record PolitiqueAdresseFournisseur(boolean estReseauInterneAdmis) {

    static final String INVALIDE = "locataire.fournisseur.adresse-invalide";
    private static final int LONGUEUR_MAXIMALE = 500;
    private static final Pattern ADRESSE_IP = Pattern.compile("[0-9.]+|\\[.*|0x.*");
    private static final Pattern INTERNE = Pattern.compile("localhost|[^.]+|.*\\.(localhost|local|internal|lan|home\\.arpa)");

    public String verifier(String champ, String valeur) {
        URI adresse = lire(champ, valeur);
        boolean estFormeValide = adresse.getHost() != null && adresse.getUserInfo() == null && adresse.getFragment() == null
                && adresse.getQuery() == null;
        if (!estFormeValide || !estSchemaAdmis(adresse) || estHoteRefuse(adresse)) {
            throw ValidationEchouee.surLeChamp(champ, INVALIDE);
        }
        return valeur;
    }

    private static URI lire(String champ, String valeur) {
        if (valeur == null || valeur.isBlank() || valeur.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp(champ, INVALIDE);
        }
        try {
            return URI.create(valeur);
        } catch (IllegalArgumentException illisible) {
            throw ValidationEchouee.surLeChamp(champ, INVALIDE);
        }
    }

    private boolean estSchemaAdmis(URI adresse) {
        return "https".equals(adresse.getScheme()) || estReseauInterneAdmis && "http".equals(adresse.getScheme());
    }

    private boolean estHoteRefuse(URI adresse) {
        String hote = adresse.getHost().toLowerCase(Locale.ROOT);
        return !estReseauInterneAdmis && (ADRESSE_IP.matcher(hote).matches() || INTERNE.matcher(hote).matches());
    }
}
