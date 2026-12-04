package ca.vinaitsolution.vinafoodservice.tarification.api.dto;

/** Lignes de prix en quarantaine, listes en examen et listes rejetées du tenant. */
public record ResumeQuarantaineReponse(long lignesEnQuarantaine, long listesEnExamen, long listesRejetees) {
}
