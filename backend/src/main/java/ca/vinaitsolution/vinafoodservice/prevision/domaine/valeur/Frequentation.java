package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.util.Objects;

/** Présences prévues d'un repas (VF-16) et leur intervalle, en personnes : la base de la quantité recommandée. */
public record Frequentation(int valeur, Intervalle intervalle) {

    public Frequentation {
        Objects.requireNonNull(intervalle, "intervalle");
        if (valeur < 0) {
            throw new IllegalArgumentException("Fréquentation négative : " + valeur);
        }
    }
}
