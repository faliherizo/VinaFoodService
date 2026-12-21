package ca.vinaitsolution.vinafoodservice.finance.api.dto;

/** Motif de l'annulation d'un transfert en transit, ou de son refus à l'arrivée (exigé, 500 caractères au plus). */
public record AnnulationTransfertDemande(String motif) {
}
