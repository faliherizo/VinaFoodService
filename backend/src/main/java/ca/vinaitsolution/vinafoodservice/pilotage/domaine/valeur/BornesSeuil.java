package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.util.Objects;

/** Unité, bornes incluses et valeur par défaut du seuil d'un type d'alerte (EF-47). */
public record BornesSeuil(UniteSeuil unite, int minimum, int maximum, int parDefaut) {

    public BornesSeuil {
        Objects.requireNonNull(unite, "unite");
        if (minimum > maximum || parDefaut < minimum || parDefaut > maximum) {
            throw new IllegalArgumentException("Bornes du seuil incohérentes : " + minimum + ".." + maximum + ", " + parDefaut);
        }
    }

    public boolean admet(int seuil) {
        return seuil >= minimum && seuil <= maximum;
    }
}
