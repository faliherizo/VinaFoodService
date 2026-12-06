package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

import java.math.BigDecimal;

/** Coût estimé d'une proposition ; montant nul pour qui ne lit pas les coûts du site. */
public record CoutTraiteurReponse(BigDecimal montant, boolean estPartiel) {
}
