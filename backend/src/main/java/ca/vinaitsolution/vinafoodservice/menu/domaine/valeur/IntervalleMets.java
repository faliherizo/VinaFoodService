package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/** Intervalle du coût par portion d'un mets au site (EF-12), tel que le coût de revient le publie. */
public enum IntervalleMets {
    MOINS_CHER,
    NEUTRE,
    PLUS_CHER;

    /** L'intervalle publié sous ce nom ; aucun pour un nom inconnu (le mets n'est alors pas classé). */
    public static Optional<IntervalleMets> deNom(String nom) {
        return Arrays.stream(values()).filter(intervalle -> intervalle.name().equals(nom)).findFirst();
    }
}
