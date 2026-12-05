package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

/** Bornes du seuil d'une stratégie (inclusives). */
public record BornesSeuil(int minimum, int maximum) {

    public BornesSeuil {
        if (minimum > maximum) {
            throw new IllegalArgumentException("Bornes inversées");
        }
    }

    public boolean contient(int seuil) {
        return seuil >= minimum && seuil <= maximum;
    }
}
