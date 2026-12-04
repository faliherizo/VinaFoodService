package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

/** Présence d'un allergène, reprise du catalogue (VF-02) : {@code CONTIENT} l'emporte sur {@code TRACES} (ADR 0113). */
public enum PresenceAllergene {
    CONTIENT,
    TRACES;

    public PresenceAllergene laPlusForte(PresenceAllergene autre) {
        return this == CONTIENT || autre == CONTIENT ? CONTIENT : TRACES;
    }
}
