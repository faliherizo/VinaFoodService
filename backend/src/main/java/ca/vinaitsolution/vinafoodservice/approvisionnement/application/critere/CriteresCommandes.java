package ca.vinaitsolution.vinafoodservice.approvisionnement.application.critere;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Critères d'une liste de commandes : filtres saisis (site, fournisseur, état), puis visibilité de l'utilisateur — les sites de sa
 * portée (vide : tout le tenant) ou, pour un utilisateur rattaché à un fournisseur, ses seules commandes envoyées (ADR 0101, 0139).
 */
public record CriteresCommandes(Filtres filtres, Optional<Set<SiteId>> sites, Optional<FournisseurId> fournisseurRattache) {

    /** Filtres facultatifs de la liste. */
    public record Filtres(Optional<SiteId> site, Optional<FournisseurId> fournisseur, Optional<EtatCommandeFournisseur> etat) {

        public static final Filtres AUCUN = new Filtres(Optional.empty(), Optional.empty(), Optional.empty());

        public Filtres {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(fournisseur, "fournisseur");
            Objects.requireNonNull(etat, "etat");
        }
    }

    public CriteresCommandes {
        Objects.requireNonNull(filtres, "filtres");
        sites = sites.map(Set::copyOf);
        Objects.requireNonNull(fournisseurRattache, "fournisseurRattache");
    }
}
