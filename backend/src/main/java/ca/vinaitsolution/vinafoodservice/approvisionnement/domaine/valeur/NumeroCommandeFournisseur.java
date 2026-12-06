package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;

/** Numéro lisible d'une commande, unique dans le tenant : « C-2026-0142 » (année de la préparation, rang dans l'année). */
public record NumeroCommandeFournisseur(String valeur) {

    static final int RANG_MAXIMAL = 999_999;

    public NumeroCommandeFournisseur {
        Objects.requireNonNull(valeur, "valeur");
        if (!valeur.matches("C-\\d{4}-\\d{4,6}")) {
            throw new IllegalArgumentException("Numéro de commande mal formé");
        }
    }

    /** @throws IllegalArgumentException hors des bornes de l'année (4 chiffres) ou du rang (1 à 999 999) */
    public static NumeroCommandeFournisseur de(int annee, int rang) {
        if (rang < 1 || rang > RANG_MAXIMAL) {
            throw new IllegalArgumentException("Rang de commande hors bornes");
        }
        return new NumeroCommandeFournisseur(String.format("C-%04d-%04d", annee, rang));
    }
}
