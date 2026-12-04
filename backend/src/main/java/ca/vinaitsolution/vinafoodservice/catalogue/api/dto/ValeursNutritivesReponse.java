package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.util.List;

/** Valeurs nutritives (EF-30) ; {@code portion} nulle pour une base de 100 g ; {@code reference} : norme des valeurs quotidiennes. */
public record ValeursNutritivesReponse(String base, PortionReponse portion, String source, String reference,
                                       List<NutrimentReponse> nutriments) {
}
