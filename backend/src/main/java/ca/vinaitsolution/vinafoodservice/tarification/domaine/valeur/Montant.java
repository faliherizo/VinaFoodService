package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Prix unitaire, dans la devise unique du tenant (ADR 0112) : décimal strictement positif, au plus {@code 1 000 000}, au plus
 * {@value #DECIMALES} décimales, conservé à {@value #DECIMALES} décimales ({@code NUMERIC(14, 4)}).
 */
public record Montant(BigDecimal valeur) {

    public static final int DECIMALES = 4;
    static final String INVALIDE = "tarification.prix.invalide";
    private static final BigDecimal MAXIMUM = new BigDecimal("1000000");
    private static final Pattern SAISIE = Pattern.compile("\\d{1,7}([.,]\\d{1,4})?");

    public Montant {
        if (valeur == null || valeur.signum() <= 0 || valeur.compareTo(MAXIMUM) > 0
                || valeur.stripTrailingZeros().scale() > DECIMALES) {
            throw ValidationEchouee.surLeChamp("prix", INVALIDE);
        }
        valeur = valeur.setScale(DECIMALES);
    }

    /** Montant écrit dans un fichier : chiffres, point ou virgule décimale ; vide s'il est illisible ou hors bornes. */
    public static Optional<Montant> lire(String saisi) {
        if (!SAISIE.matcher(saisi).matches()) {
            return Optional.empty();
        }
        BigDecimal valeur = new BigDecimal(saisi.replace(',', '.'));
        return valeur.signum() > 0 && valeur.compareTo(MAXIMUM) <= 0 ? Optional.of(new Montant(valeur)) : Optional.empty();
    }
}
