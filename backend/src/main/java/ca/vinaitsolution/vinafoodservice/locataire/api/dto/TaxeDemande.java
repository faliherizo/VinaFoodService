package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

import java.math.BigDecimal;

/** Taxe saisie (MT-10 c, règle 2) ; le code n'est lu qu'à la création. */
public record TaxeDemande(String code, String libelle, BigDecimal taux, Integer ordre, Boolean estActive) {
}
