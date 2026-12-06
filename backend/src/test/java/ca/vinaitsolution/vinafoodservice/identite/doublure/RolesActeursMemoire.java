package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesActeurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Rôles des personnes en mémoire, par tenant : triés, sans doublon ; une personne sans rôle est absente. */
public class RolesActeursMemoire implements RolesActeurs {

    private final Map<LocataireId, Map<Acteur, Set<String>>> parTenant = new HashMap<>();

    public synchronized void attribuer(LocataireId locataire, Acteur acteur, List<String> roles) {
        parTenant.computeIfAbsent(locataire, cle -> new HashMap<>()).computeIfAbsent(acteur, cle -> new TreeSet<>()).addAll(roles);
    }

    @Override
    public synchronized Map<Acteur, List<String>> roles(LocataireId locataire, Set<Acteur> acteurs) {
        if (acteurs.size() > ACTEURS_MAX) {
            throw new IllegalArgumentException("au plus " + ACTEURS_MAX + " personnes par lecture : " + acteurs.size());
        }
        Map<Acteur, List<String>> roles = new HashMap<>();
        parTenant.getOrDefault(locataire, Map.of()).forEach((acteur, noms) -> {
            if (acteurs.contains(acteur) && !noms.isEmpty()) {
                roles.put(acteur, List.copyOf(noms));
            }
        });
        return Map.copyOf(roles);
    }
}
