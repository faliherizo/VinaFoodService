package ca.vinaitsolution.vinafoodservice.configuration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesAttribues;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.RoleTenantVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Rôles du tenant et rôles attribués à des personnes, fixés par l'essai (tout tenant confondu). */
public final class RolesFixes implements RolesAttribues {

    public final List<RoleTenantVue> roles = new ArrayList<>();
    public final Map<String, Set<UUID>> attribues = new HashMap<>();

    public UUID role(String nom) {
        UUID id = UUID.nameUUIDFromBytes(nom.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        roles.add(new RoleTenantVue(id, nom));
        return id;
    }

    @Override
    public List<RoleTenantVue> roles(LocataireId locataire) {
        return List.copyOf(roles);
    }

    @Override
    public Map<UUID, Set<String>> membres(LocataireId locataire, Set<UUID> demandes) {
        Map<UUID, Set<String>> membres = new HashMap<>();
        attribues.forEach((sujet, duSujet) -> duSujet.stream().filter(demandes::contains)
                .forEach(role -> membres.computeIfAbsent(role, cle -> new java.util.HashSet<>()).add(sujet)));
        return membres;
    }

    @Override
    public Set<UUID> rolesDe(LocataireId locataire, Acteur acteur) {
        return attribues.getOrDefault(acteur.sujet(), Set.of());
    }
}
