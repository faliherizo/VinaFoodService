package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

/** Le contrat OpenAPI n'est exposé que là où il est activé (local, test) ; en production la route n'existe pas. */
@Component
@ConditionalOnProperty(name = "springdoc.api-docs.enabled", havingValue = "true")
public class ReglesAccesDocumentation implements ReglesAcces {

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, "/v3/api-docs", "/v3/api-docs/**").permitAll();
    }
}
