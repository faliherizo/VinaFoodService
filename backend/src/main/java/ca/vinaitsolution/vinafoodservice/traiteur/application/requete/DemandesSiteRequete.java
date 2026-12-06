package ca.vinaitsolution.vinafoodservice.traiteur.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Demandes d'un site, filtrées par état (tous si aucun n'est nommé). */
public record DemandesSiteRequete(LocataireId locataire, Optional<UUID> siteId, List<String> etats, Pagination pagination) {

    public DemandesSiteRequete {
        etats = etats == null ? List.of() : List.copyOf(etats);
    }
}
