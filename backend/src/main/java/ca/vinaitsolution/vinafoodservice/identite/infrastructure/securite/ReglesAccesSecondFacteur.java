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
 * Annuaire, second facteur et plages internes (VM-06, ADR 0045). Trois routes publiques, déclarées une à une : on y lit les modes de
 * connexion d'une organisation, on s'y connecte par l'annuaire, on y relève le défi du second facteur (le défi fait foi). L'état et
 * l'enrôlement du second facteur sont réservés aux sessions de la plateforme (locale ou annuaire) : une session d'un fournisseur
 * d'identité fédéré porte son propre MFA. L'administration suit la matrice du module (lecture, administration).
 */
@Component
public class ReglesAccesSecondFacteur implements ReglesAcces {

    static final String CONNEXION = "/api/v1/connexion";
    static final String ACCES = "/api/v1/acces";
    static final String SECOND_FACTEUR = CONNEXION + "/second-facteur";

    private final String emetteur;

    public ReglesAccesSecondFacteur(CleSessionLocale cle) {
        this.emetteur = cle.emetteur();
    }

    @Override
    public void appliquer(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, CONNEXION + "/modes").permitAll()
                .requestMatchers(HttpMethod.POST, CONNEXION + "/annuaire/sessions", SECOND_FACTEUR).permitAll()
                .requestMatchers(HttpMethod.GET, SECOND_FACTEUR).access(this::sessionDeLaPlateforme)
                .requestMatchers(HttpMethod.POST, SECOND_FACTEUR + "/enrolement", SECOND_FACTEUR + "/enrolement/confirmation")
                .access(this::sessionDeLaPlateforme)
                .requestMatchers(HttpMethod.GET, ACCES + "/annuaire", ACCES + "/annuaire/groupes", ACCES + "/reseaux-internes")
                .hasAuthority(ReglesAccesIdentite.LIRE)
                .requestMatchers(HttpMethod.GET, ACCES + "/journal-acces").hasAuthority(ReglesAccesIdentite.ADMINISTRER)
                .requestMatchers(HttpMethod.PUT, ACCES + "/annuaire").hasAuthority(ReglesAccesIdentite.ADMINISTRER)
                .requestMatchers(HttpMethod.POST, ACCES + "/annuaire/groupes", ACCES + "/reseaux-internes")
                .hasAuthority(ReglesAccesIdentite.ADMINISTRER)
                .requestMatchers(HttpMethod.DELETE, ACCES + "/annuaire/groupes/*", ACCES + "/reseaux-internes/*",
                        ACCES + "/utilisateurs/*/second-facteur").hasAuthority(ReglesAccesIdentite.ADMINISTRER);
    }

    AuthorizationDecision sessionDeLaPlateforme(Supplier<? extends Authentication> authentification, RequestAuthorizationContext contexte) {
        boolean estPlateforme = authentification.get() instanceof JwtAuthenticationToken jeton
                && emetteur.equals(jeton.getToken().getClaimAsString(RevendicationsJeton.EMETTEUR));
        return new AuthorizationDecision(estPlateforme);
    }
}
