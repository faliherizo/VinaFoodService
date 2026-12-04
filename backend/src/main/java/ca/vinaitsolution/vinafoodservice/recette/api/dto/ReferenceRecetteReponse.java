package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.util.Map;
import java.util.UUID;

/** Valeur d'un catalogue désigné ; seules celles en vigueur se proposent à la saisie. */
public record ReferenceRecetteReponse(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {
}
