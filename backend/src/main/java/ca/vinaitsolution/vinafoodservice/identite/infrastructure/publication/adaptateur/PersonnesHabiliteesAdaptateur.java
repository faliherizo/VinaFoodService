package ca.vinaitsolution.vinafoodservice.identite.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PersonnesHabilitees;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PersonneHabiliteeVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.UtilisateurDepot;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Comptes actifs détenant une permission par un rôle attribué (VM-09), dans la portée du tenant : la même règle que la
 * résolution des permissions (attribution → rôle → permission), toutes portées et toutes sources confondues.
 */
@Component
public class PersonnesHabiliteesAdaptateur implements PersonnesHabilitees {

    private static final Pattern FORME_UUID = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private final UtilisateurDepot utilisateurs;
    private final PorteeLocataire portee;

    public PersonnesHabiliteesAdaptateur(UtilisateurDepot utilisateurs, PorteeLocataire portee) {
        this.utilisateurs = utilisateurs;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PersonneHabiliteeVue> detenant(LocataireId locataire, String permission, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<PersonneHabiliteeVue> page = utilisateurs.habilites(locataire.valeur(), permission,
                PageRequest.of(pagination.page() - 1, pagination.taille()));
        return new Page<>(page.getContent(), pagination.page(), pagination.taille(), page.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PersonneHabiliteeVue> parId(LocataireId locataire, String utilisateurId, String permission) {
        if (utilisateurId == null || !FORME_UUID.matcher(utilisateurId).matches()) {
            return Optional.empty();
        }
        portee.appliquer(locataire);
        return utilisateurs.habilite(locataire.valeur(), permission, UUID.fromString(utilisateurId));
    }
}
