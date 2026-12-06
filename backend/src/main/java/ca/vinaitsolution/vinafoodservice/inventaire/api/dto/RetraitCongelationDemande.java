package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.math.BigDecimal;

/** Portions d'un surplus congelé sorties du congélateur. */
public record RetraitCongelationDemande(BigDecimal quantite) {
}
