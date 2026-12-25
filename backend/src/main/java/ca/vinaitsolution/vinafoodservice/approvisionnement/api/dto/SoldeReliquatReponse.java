package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.time.Instant;

/** Solde du reliquat (VF-91) : motif, sujet de la personne qui l'a soldé, instant. */
public record SoldeReliquatReponse(String motif, String par, Instant le) {
}
