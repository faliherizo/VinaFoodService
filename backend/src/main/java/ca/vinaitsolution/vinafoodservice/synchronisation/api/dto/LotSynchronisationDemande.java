package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.util.List;

/** Lot de saisies de la tablette, rejouées dans l'ordre (1 à 100). */
public record LotSynchronisationDemande(List<OperationSynchronisationDemande> operations) {
}
