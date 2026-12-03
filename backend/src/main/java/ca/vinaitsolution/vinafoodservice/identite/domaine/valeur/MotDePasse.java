package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/**
 * Mot de passe saisi, en clair le temps de la requête : jamais conservé, jamais journalisé. Ce n'est pas un record, pour qu'aucune
 * sérialisation ni {@code toString()} ne le divulgue. Sa longueur est bornée avant tout hachage (coût du calcul).
 */
public final class MotDePasse {

    public static final String CHAMP = "motDePasse";
    static final String REQUIS = "identite.mot-de-passe.requis";
    static final int LONGUEUR_ABSOLUE = 1024;

    private final String secret;

    public MotDePasse(String secret) {
        if (secret == null || secret.isEmpty()) {
            throw ValidationEchouee.surLeChamp(CHAMP, REQUIS);
        }
        if (secret.length() > LONGUEUR_ABSOLUE) {
            throw ValidationEchouee.surLeChamp(CHAMP, RegleMotDePasse.LONGUEUR_MAXIMALE.code());
        }
        this.secret = secret;
    }

    /** À ne remettre qu'à la fonction de hachage et à la politique. */
    public String reveler() {
        return secret;
    }

    @Override
    public String toString() {
        return "MotDePasse[***]";
    }
}
