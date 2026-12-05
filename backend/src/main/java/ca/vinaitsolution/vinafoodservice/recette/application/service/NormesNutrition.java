package ca.vinaitsolution.vinafoodservice.recette.application.service;

import ca.vinaitsolution.vinafoodservice.recette.application.port.NormeRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.politique.PolitiqueArrondiEtiquetage;

import java.util.Objects;

/** Normes de la valeur nutritive : le tableau et les valeurs quotidiennes du catalogue, l'arrondi de l'étiquette (ADR 0118). */
public record NormesNutrition(NormeRecette norme, PolitiqueArrondiEtiquetage arrondi) {

    public NormesNutrition {
        Objects.requireNonNull(norme, "norme");
        Objects.requireNonNull(arrondi, "arrondi");
    }
}
