package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.identite.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ResolutionPermissions;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesAttribues;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.RoleTenantVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.FiltreModules;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AbonnesAlertesPilotage;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Abonnés aux alertes hors requête (VF-50, ADR 0178) : rôles et membres par le port publié de l'identité ; permissions résolues
 * comme celles d'une requête (rôles, organisation partenaire, puis modules actifs du tenant) ; le calcul s'exécute avec ces
 * permissions comme détail de l'authentification du fil, que la portée de la requête lit (ADR 0101). Le contexte précédent est
 * toujours rétabli. L'authentification posée n'accorde aucune autorité : elle ne sert qu'au calcul, jamais à une route.
 */
@Component
public class AbonnesAlertesAdaptateur implements AbonnesAlertesPilotage {

    static final String CLE = "pilotage.avis-alertes";

    private final RolesAttribues roles;
    private final ResolutionPermissions resolution;
    private final FiltreModules filtre;

    public AbonnesAlertesAdaptateur(RolesAttribues roles, ResolutionPermissions resolution, FiltreModules filtre) {
        this.roles = roles;
        this.resolution = resolution;
        this.filtre = filtre;
    }

    @Override
    public List<RoleTenantVue> roles(LocataireId locataire) {
        return roles.roles(locataire);
    }

    @Override
    public Map<UUID, Set<String>> membres(LocataireId locataire, Set<UUID> demandes) {
        return roles.membres(locataire, demandes);
    }

    @Override
    public PermissionsEffectivesVue permissions(LocataireId locataire, String sujet) {
        return filtre.restreindre(locataire, resolution.permissions(locataire, sujet));
    }

    @Override
    public <T> T sous(PermissionsEffectivesVue permissions, Supplier<T> calcul) {
        SecurityContext precedent = SecurityContextHolder.getContext();
        SecurityContext contexte = SecurityContextHolder.createEmptyContext();
        AnonymousAuthenticationToken authentification = new AnonymousAuthenticationToken(CLE, CLE,
                AuthorityUtils.createAuthorityList("ROLE_AVIS_ALERTES"));
        authentification.setDetails(permissions);
        contexte.setAuthentication(authentification);
        SecurityContextHolder.setContext(contexte);
        try {
            return calcul.get();
        } finally {
            SecurityContextHolder.setContext(precedent);
        }
    }
}
