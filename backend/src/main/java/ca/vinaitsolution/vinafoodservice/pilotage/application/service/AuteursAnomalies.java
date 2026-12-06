package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesActeurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Auteurs d'une anomalie réduits à leurs rôles (EF-63) : jamais leur nom ni leur sujet — une anomalie se partage sans donnée
 * personnelle superflue. Au-delà de la borne du port, les rôles ne sont pas lus (le nombre d'auteurs reste publié).
 */
public final class AuteursAnomalies {

    private final RolesActeurs roles;

    public AuteursAnomalies(RolesActeurs roles) {
        this.roles = Objects.requireNonNull(roles, "roles");
    }

    /** Rôles de ces personnes, lus en une fois. */
    public Map<Acteur, List<String>> lire(LocataireId locataire, Set<Acteur> auteurs) {
        return auteurs.size() > RolesActeurs.ACTEURS_MAX ? Map.of() : roles.roles(locataire, auteurs);
    }

    /** Rôles distincts de ces auteurs, triés et joints ; vide si aucun n'est connu. */
    public static String joints(Collection<Acteur> auteurs, Map<Acteur, List<String>> roles) {
        return auteurs.stream().flatMap(auteur -> roles.getOrDefault(auteur, List.of()).stream())
                .collect(Collectors.toCollection(TreeSet::new)).stream().collect(Collectors.joining(", "));
    }
}
