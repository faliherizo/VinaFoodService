package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;

import java.util.Optional;

/** Envois de la boîte d'envoi comptable, d'un état ou de tous (VF-27). */
public record ListerEnvoisComptablesRequete(LocataireId locataire, Optional<EtatEnvoi> etat, Pagination pagination) {
}
