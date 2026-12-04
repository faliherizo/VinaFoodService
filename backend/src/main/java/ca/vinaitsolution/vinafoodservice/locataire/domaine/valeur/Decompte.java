package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

/** Nombre d'éléments relevés (utilisateurs actifs, sites actifs) : jamais négatif (VF-32). */
public record Decompte(long valeur) {

    public Decompte {
        if (valeur < 0) {
            throw new IllegalArgumentException("Un décompte n'est jamais négatif");
        }
    }
}
