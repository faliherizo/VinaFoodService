package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.util.List;

/** Listes de choix du bottin. */
public record ReferencesRecetteReponse(List<ReferenceRecetteReponse> typesPlat, List<ReferenceRecetteReponse> modesCuisson,
                                       List<ReferenceRecetteReponse> ustensiles, List<ReferenceRecetteReponse> unites,
                                       List<ReferenceRecetteReponse> allergenes, List<ReferenceRecetteReponse> categories) {
}
