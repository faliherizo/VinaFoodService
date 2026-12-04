package ca.vinaitsolution.vinafoodservice.tarification.application.critere;

import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

/**
 * Filtre fournisseur de la liste des contrats, le jour auquel leur état est évalué, et les sites du périmètre de l'utilisateur
 * (vide : tout le tenant ; sinon les seuls contrats qui desservent un de ces sites, ADR 0139).
 */
public record CriteresContrats(Optional<FournisseurId> fournisseur, LocalDate aujourdhui, Optional<Set<SiteId>> sites) {

    public CriteresContrats {
        sites = sites.map(Set::copyOf);
    }

    /** Filtres d'un utilisateur qui voit tout le tenant. */
    public CriteresContrats(Optional<FournisseurId> fournisseur, LocalDate aujourdhui) {
        this(fournisseur, aujourdhui, Optional.empty());
    }
}
