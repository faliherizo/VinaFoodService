package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Client public chez le fournisseur : identifiant, audience des jetons de l'API et étendue à demander. Aucun secret. */
public record ClientOidc(String clientId, String audience, String etendue) {

    static final String CLIENT_INVALIDE = "locataire.fournisseur.client-invalide";
    static final String AUDIENCE_INVALIDE = "locataire.fournisseur.audience-invalide";
    static final String ETENDUE_INVALIDE = "locataire.fournisseur.etendue-invalide";
    private static final Pattern VALEUR = Pattern.compile("[!-~&&[^\"\\\\<>]]{1,300}");

    public ClientOidc {
        exiger("clientId", clientId, CLIENT_INVALIDE);
        exiger("audience", audience, AUDIENCE_INVALIDE);
        exiger("etendue", etendue, ETENDUE_INVALIDE);
    }

    private static void exiger(String champ, String valeur, String code) {
        if (valeur == null || !VALEUR.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp(champ, code);
        }
    }
}
