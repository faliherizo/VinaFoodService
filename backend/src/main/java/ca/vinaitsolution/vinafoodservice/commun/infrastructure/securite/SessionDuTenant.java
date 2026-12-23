package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

import java.util.function.Supplier;

/**
 * Règle des routes ouvertes à toute session d'un tenant sans permission (la session, l'aide d'un écran, mes avis…) : seul un jeton
 * de tenant y passe. Le jeton de la console de la plateforme ne porte aucun tenant (ADR 0011) ; il est refusé ici (403), comme sur
 * toute route de tenant gardée par une permission, avant d'atteindre un contrôleur qui lit le tenant du jeton (ADR 0004, VF-84).
 * Sans authentification, le refus devient 401 (point d'entrée du serveur de ressources).
 */
public final class SessionDuTenant {

    private SessionDuTenant() {
    }

    public static AuthorizationDecision verifier(Supplier<? extends Authentication> authentification, RequestAuthorizationContext contexte) {
        boolean estTenant = authentification.get() instanceof JwtAuthenticationToken jeton
                && jeton.getToken().hasClaim(RevendicationsJeton.LOCATAIRE);
        return new AuthorizationDecision(estTenant);
    }
}
