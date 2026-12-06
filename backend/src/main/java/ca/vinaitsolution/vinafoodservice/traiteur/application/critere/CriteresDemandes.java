package ca.vinaitsolution.vinafoodservice.traiteur.application.critere;

import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.EtatDemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;

import java.util.Objects;
import java.util.Set;

/** Site et états retenus (au moins un) d'une liste de demandes. */
public record CriteresDemandes(SiteId site, Set<EtatDemandeTraiteur> etats) {

    public CriteresDemandes {
        Objects.requireNonNull(site, "site");
        etats = Set.copyOf(etats);
        if (etats.isEmpty()) {
            throw new IllegalArgumentException("Au moins un état");
        }
    }
}
