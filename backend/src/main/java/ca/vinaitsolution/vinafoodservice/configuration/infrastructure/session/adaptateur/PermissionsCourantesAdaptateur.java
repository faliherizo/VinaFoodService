package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.session.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.configuration.application.port.PermissionsCourantes;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

/** Permissions effectives de la requête : autorités posées par la sécurité après résolution côté serveur (MT-07). */
@Component
public class PermissionsCourantesAdaptateur implements PermissionsCourantes {

    private final ContexteUtilisateur utilisateur;

    public PermissionsCourantesAdaptateur(ContexteUtilisateur utilisateur) {
        this.utilisateur = utilisateur;
    }

    @Override
    public String sujet() {
        return utilisateur.acteur().sujet();
    }

    @Override
    public Set<String> permissions() {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .collect(Collectors.toUnmodifiableSet());
    }
}
