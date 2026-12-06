package ca.vinaitsolution.vinafoodservice.inventaire.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.util.Optional;

/** Lots d'un site (EF-34), d'une denrée au besoin ; {@code aEcheance} : seulement ceux qui approchent de leur échéance ou l'ont passée. */
public record LotsSiteRequete(LocataireId locataire, SiteId site, Filtre filtre, Pagination pagination) {

    /** Denrée et restriction aux lots à échéance. */
    public record Filtre(Optional<DenreeId> denree, boolean aEcheance) {
    }
}
