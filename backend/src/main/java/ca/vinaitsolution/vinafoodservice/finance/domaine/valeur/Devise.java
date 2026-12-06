package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Devise d'une facture et des demandes qui en découlent : code ISO 4217 de trois lettres majuscules (dollar canadien par défaut). */
public record Devise(String code) {

    public static final String INVALIDE = "finance.facture.devise-invalide";
    private static final Pattern FORME = Pattern.compile("[A-Z]{3}");
    public static final Devise CAD = new Devise("CAD");

    /** @throws ValidationEchouee sur {@code devise} si le code n'a pas la forme ISO 4217 */
    public Devise {
        if (code == null || !FORME.matcher(code).matches()) {
            throw ValidationEchouee.surLeChamp("devise", INVALIDE);
        }
    }
}
