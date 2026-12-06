package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Transferts d'un site (exigé) : envoyés, reçus ou à approuver. */
public record ListerTransfertsRequete(LocataireId locataire, Optional<UUID> site, Optional<String> sens, Pagination pagination) {
}
