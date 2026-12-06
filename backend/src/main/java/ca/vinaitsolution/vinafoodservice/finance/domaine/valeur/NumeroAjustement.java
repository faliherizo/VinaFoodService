package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;

/** Numéro lisible d'une demande, unique dans le tenant : {@code CR-AAAA-NNNN} pour un crédit, {@code CH-AAAA-NNNN} pour une charge. */
public record NumeroAjustement(String valeur) {

    public NumeroAjustement {
        Objects.requireNonNull(valeur, "valeur");
    }

    public static NumeroAjustement de(NatureAjustement nature, int annee, int rang) {
        return new NumeroAjustement(String.format("%s-%d-%04d", nature.prefixe(), annee, rang));
    }
}
