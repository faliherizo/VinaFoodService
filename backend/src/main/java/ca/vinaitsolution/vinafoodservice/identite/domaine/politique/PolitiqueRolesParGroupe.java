package ca.vinaitsolution.vinafoodservice.identite.domaine.politique;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CorrespondanceGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Rôles donnés par l'annuaire (DV-4.4, EF-31) : ceux des correspondances dont le groupe figure parmi les groupes que l'annuaire
 * vient de rendre pour la personne. Lus à chaque connexion : un groupe retiré ne donne plus son rôle. Comparaison des noms
 * distinctifs sans égard à la casse ni aux espaces autour des séparateurs.
 */
public final class PolitiqueRolesParGroupe {

    private PolitiqueRolesParGroupe() {
    }

    public static Set<RoleId> roles(Collection<CorrespondanceGroupe> correspondances, Collection<NomDistinctif> groupes) {
        Set<String> presents = groupes.stream().map(NomDistinctif::normalise).collect(Collectors.toSet());
        return correspondances.stream().filter(correspondance -> presents.contains(correspondance.groupe().normalise()))
                .map(CorrespondanceGroupe::role).collect(Collectors.toUnmodifiableSet());
    }
}
