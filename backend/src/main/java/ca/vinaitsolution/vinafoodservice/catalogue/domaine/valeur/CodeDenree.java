package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Code produit d'une denrée, choisi par le tenant (ex. {@code PRO-0001}) : unique dans le tenant, conservé en majuscules pour
 * qu'une casse différente ne crée pas un second produit.
 */
public record CodeDenree(String valeur) {

    static final String INVALIDE = "catalogue.denree.code-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9][A-Z0-9._-]{0,39}");

    public CodeDenree {
        String normalise = valeur == null ? "" : valeur.strip().toUpperCase(Locale.ROOT);
        if (!FORMAT.matcher(normalise).matches()) {
            throw ValidationEchouee.surLeChamp("code", INVALIDE);
        }
        valeur = normalise;
    }
}
