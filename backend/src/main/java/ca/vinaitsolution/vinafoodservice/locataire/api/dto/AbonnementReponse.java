package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

/** Abonnement du tenant (MT-10 b, CA-5) : offre souscrite (nulle s'il n'en a pas) et licences nommées utilisées. */
public record AbonnementReponse(OffreReponse offre, long licencesActives) {
}
