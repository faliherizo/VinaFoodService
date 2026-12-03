package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;

import java.util.Objects;
import java.util.Set;

/** Personne trouvée et authentifiée par l'annuaire, avec les groupes qu'il vient de rendre (lus à chaque connexion). */
public record PersonneAnnuaireVue(NomDistinctif nom, Set<NomDistinctif> groupes) {

    public PersonneAnnuaireVue {
        Objects.requireNonNull(nom, "nom");
        groupes = Set.copyOf(groupes);
    }
}
