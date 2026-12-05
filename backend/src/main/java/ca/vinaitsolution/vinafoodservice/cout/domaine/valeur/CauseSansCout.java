package ca.vinaitsolution.vinafoodservice.cout.domaine.valeur;

/** Raison pour laquelle une ligne n'est pas chiffrée : aucune offre au site à la date, ou unité inconvertible (ADR 0108). */
public enum CauseSansCout {
    SANS_PRIX,
    SANS_CONVERSION
}
