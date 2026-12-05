package ca.vinaitsolution.vinafoodservice.recette.application.service;

import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.RecetteLecture;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.ParametresNutritionRepository;

import java.util.Objects;

/** Ce que la valeur nutritive consulte : la version, les paramètres du bottin et les denrées du catalogue (VF-05b). */
public record SourcesNutrition(RecetteLecture lecture, ParametresNutritionRepository parametres, DenreesRecette denrees) {

    public SourcesNutrition {
        Objects.requireNonNull(lecture, "lecture");
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(denrees, "denrees");
    }
}
