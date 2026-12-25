package ca.vinaitsolution.vinafoodservice.approvisionnement.application.critere;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.StatutCommandeFournisseur;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Critères d'une liste de commandes : filtres saisis (site, fournisseur, état), puis visibilité de l'utilisateur — les sites de sa
 * portée (vide : tout le tenant) ou, pour un utilisateur rattaché à un fournisseur, ses seules commandes émises (ADR 0101, 0139).
 */
public record CriteresCommandes(Filtres filtres, Optional<Set<SiteId>> sites, Optional<FournisseurId> fournisseurRattache) {

    /** Filtres facultatifs de la liste : site, fournisseur, états enregistrés (vide : tous) et statut affiché (VF-92). */
    public record Filtres(Optional<SiteId> site, Optional<FournisseurId> fournisseur, Set<EtatCommandeFournisseur> etats,
                          Optional<StatutCommandeFournisseur> statut) {

        public static final Filtres AUCUN = new Filtres(Optional.empty(), Optional.empty(), Optional.empty());

        public Filtres {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(fournisseur, "fournisseur");
            etats = Set.copyOf(etats);
            Objects.requireNonNull(statut, "statut");
        }

        /** Filtre sur un seul état enregistré, s'il est donné. */
        public Filtres(Optional<SiteId> site, Optional<FournisseurId> fournisseur, Optional<EtatCommandeFournisseur> etat) {
            this(site, fournisseur, etat.map(Set::of).orElse(Set.of()), Optional.empty());
        }
    }

    public CriteresCommandes {
        Objects.requireNonNull(filtres, "filtres");
        sites = sites.map(Set::copyOf);
        Objects.requireNonNull(fournisseurRattache, "fournisseurRattache");
    }
}
