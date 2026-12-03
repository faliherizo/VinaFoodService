package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

import java.util.UUID;

/** Offre attribuée au tenant (MT-10 b, règle 3). */
public record AbonnementDemande(UUID offre) {
}
