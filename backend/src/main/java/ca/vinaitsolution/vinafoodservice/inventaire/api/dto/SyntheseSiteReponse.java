package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Synthèse de l'inventaire d'un site ; dernière prise et prise en cours {@code null} s'il n'y en a pas. */
public record SyntheseSiteReponse(UUID siteId, BigDecimal valeur, long nombreDenrees, long nombreNegatifs, long nombreHorsSeuil, int seuilEcart,
                                  DernierePriseReponse dernierePrise, PriseEnCoursReponse priseEnCours) {
}
