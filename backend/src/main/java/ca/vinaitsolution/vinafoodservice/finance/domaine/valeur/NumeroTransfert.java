package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;

/** Numéro lisible d'un transfert, unique dans le tenant : {@code T-AAAA-NNNN}, rang de l'année. */
public record NumeroTransfert(String valeur) {

    public NumeroTransfert {
        Objects.requireNonNull(valeur, "valeur");
    }

    public static NumeroTransfert de(int annee, int rang) {
        return new NumeroTransfert(String.format("T-%d-%04d", annee, rang));
    }
}
