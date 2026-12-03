package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Adresse où envoyer le lien de réinitialisation d'un compte local : forme simple contrôlée, sans espace ni saut de ligne (pas
 * d'injection d'en-tête). Renseignement personnel : masqué dans {@code toString()}.
 */
public final class CourrielCompte {

    static final String INVALIDE = "identite.compte-local.courriel-invalide";
    private static final int LONGUEUR_MAXIMALE = 254;
    private static final Pattern FORME = Pattern.compile("[^\\s@<>,;:\"()\\[\\]]{1,64}@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}");

    private final String valeur;

    public CourrielCompte(String valeur) {
        if (valeur == null || valeur.length() > LONGUEUR_MAXIMALE || !FORME.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("courriel", INVALIDE);
        }
        this.valeur = valeur;
    }

    public String reveler() {
        return valeur;
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof CourrielCompte courriel && courriel.valeur.equals(valeur);
    }

    @Override
    public int hashCode() {
        return Objects.hash(valeur);
    }

    @Override
    public String toString() {
        return "CourrielCompte[***]";
    }
}
