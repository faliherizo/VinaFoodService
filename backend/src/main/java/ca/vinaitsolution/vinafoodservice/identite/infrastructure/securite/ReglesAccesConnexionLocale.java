package ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.CleSessionLocale;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * Connexion par compte local (VM-02, ADR 0039). Quatre routes publiques, déclarées une à une — on s'y connecte, on y demande un lien,
 * on y définit son mot de passe par le jeton du lien (qui fait foi), on y lit la longueur minimale à annoncer. Le renouvellement et la
 * déconnexion sont réservés à une session locale (émetteur de la plateforme). Dans tous les profils : c'est un mode de connexion de
 * production, activé par tenant (donnée), non une commodité de développement.
 */
@Component
public class ReglesAccesConnexionLocale implements ReglesAcces {

    public static final String RACINE = "/api/v1/connexion/locale";

    private final String emetteur;

    public ReglesAccesConnexionLocale(CleSessionLocale cle) {
        this.emetteur = cle.emetteur();
    }

    @Override
    public void appliquer(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.POST, RACINE + "/sessions", RACINE + "/reinitialisations", RACINE + "/mot-de-passe")
                .permitAll()
                .requestMatchers(HttpMethod.GET, RACINE + "/politique").permitAll()
                .requestMatchers(HttpMethod.POST, RACINE + "/renouvellement", RACINE + "/deconnexion").access(this::sessionLocale);
    }

    AuthorizationDecision sessionLocale(Supplier<? extends Authentication> authentification, RequestAuthorizationContext contexte) {
        boolean estLocale = authentification.get() instanceof JwtAuthenticationToken jeton
                && emetteur.equals(jeton.getToken().getClaimAsString(RevendicationsJeton.EMETTEUR));
        return new AuthorizationDecision(estLocale);
    }
}
