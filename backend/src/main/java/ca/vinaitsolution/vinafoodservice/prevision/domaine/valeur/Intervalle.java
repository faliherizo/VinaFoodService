package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

/** Intervalle d'une prévision, en personnes : 0 ≤ minimum ≤ maximum. */
public record Intervalle(int minimum, int maximum) {

    public Intervalle {
        if (minimum < 0 || maximum < minimum) {
            throw new IllegalArgumentException("Intervalle incohérent : " + minimum + " à " + maximum);
        }
    }

    public static Intervalle ponctuel(int valeur) {
        return new Intervalle(valeur, valeur);
    }
}
