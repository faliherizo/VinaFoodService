package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Demandes de crédit ou de charge, filtrées par état et par fournisseur, et page. */
public record ListerDemandesRequete(LocataireId locataire, Optional<String> etat, Optional<UUID> fournisseur, Pagination pagination) {
}
