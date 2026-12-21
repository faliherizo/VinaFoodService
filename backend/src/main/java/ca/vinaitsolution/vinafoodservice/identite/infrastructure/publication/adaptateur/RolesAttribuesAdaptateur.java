package ca.vinaitsolution.vinafoodservice.identite.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesAttribues;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.RoleTenantVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.AttributionDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.RoleDepot;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Rôles du tenant et sujets de leurs membres actifs (VF-50), dans la portée du tenant : la même règle que la résolution des
 * permissions (attribution d'un rôle à un compte actif, toute portée et toute source confondues).
 */
@Component
public class RolesAttribuesAdaptateur implements RolesAttribues {

    private final RoleDepot roles;
    private final AttributionDepot attributions;
    private final PorteeLocataire portee;

    public RolesAttribuesAdaptateur(RoleDepot roles, AttributionDepot attributions, PorteeLocataire portee) {
        this.roles = roles;
        this.attributions = attributions;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleTenantVue> roles(LocataireId locataire) {
        portee.appliquer(locataire);
        return roles.parNom(locataire.valeur());
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Set<String>> membres(LocataireId locataire, Set<UUID> demandes) {
        if (demandes.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        Map<UUID, Set<String>> membres = new HashMap<>();
        attributions.membres(locataire.valeur(), demandes, Limit.of(MEMBRES_MAX))
                .forEach(membre -> membres.computeIfAbsent(membre.roleId(), role -> new HashSet<>()).add(membre.sujet()));
        return membres;
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> rolesDe(LocataireId locataire, Acteur acteur) {
        portee.appliquer(locataire);
        return Set.copyOf(attributions.rolesDuSujet(locataire.valeur(), acteur.sujet()));
    }
}
