package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;

import java.util.Set;

/**
 * Contribution d'un module à la matrice route × permission (ADR 0007). Chaque module déclare ses routes ; toute route non
 * déclarée est refusée par la configuration commune (refus par défaut).
 */
public interface ReglesAcces {

    void appliquer(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations);

    /**
     * Permissions que ce module définit, attribuables par les rôles du tenant (MT-07) : les déclarer ici les rend connues du
     * catalogue sans toucher au module identite (ouvert/fermé). Les permissions {@code plateforme.*} n'en font jamais partie.
     */
    default Set<String> permissions() {
        return Set.of();
    }

    /**
     * Celles de ses {@link #permissions()} qui sont des fonctions administratives (ENF-10, ADR 0111) : le tenant peut y exiger le
     * second facteur. Marquées ici, jamais déduites du nom : une permission nouvelle n'est protégée que si son module le dit, et le
     * test d'architecture des routes d'administration le vérifie.
     */
    default Set<String> permissionsAdministratives() {
        return Set.of();
    }
}
