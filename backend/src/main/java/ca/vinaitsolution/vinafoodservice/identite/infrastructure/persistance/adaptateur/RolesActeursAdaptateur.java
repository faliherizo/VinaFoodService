package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesActeurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.AttributionDepot;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Noms des rôles des personnes du tenant, publiés aux autres modules pour réduire un auteur à son rôle (EF-62, EF-63). */
@Component
public class RolesActeursAdaptateur implements RolesActeurs {

    private final AttributionDepot attributions;
    private final PorteeLocataire portee;

    public RolesActeursAdaptateur(AttributionDepot attributions, PorteeLocataire portee) {
        this.attributions = attributions;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Acteur, List<String>> roles(LocataireId locataire, Set<Acteur> acteurs) {
        if (acteurs.size() > ACTEURS_MAX) {
            throw new IllegalArgumentException("au plus " + ACTEURS_MAX + " personnes par lecture : " + acteurs.size());
        }
        if (acteurs.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        Map<Acteur, List<String>> roles = new LinkedHashMap<>();
        attributions.rolesDesSujets(locataire.valeur(), acteurs.stream().map(Acteur::sujet).toList())
                .forEach(role -> roles.computeIfAbsent(new Acteur(role.sujet()), cle -> new ArrayList<>()).add(role.nom()));
        roles.replaceAll((acteur, noms) -> List.copyOf(noms));
        return Map.copyOf(roles);
    }
}
