package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;

/** Substitution constatée : description, prix par unité de commande (absent : prix convenu), acceptation. */
public record SubstitutionReceptionReponse(String description, BigDecimal prix, boolean estAcceptee) {
}
