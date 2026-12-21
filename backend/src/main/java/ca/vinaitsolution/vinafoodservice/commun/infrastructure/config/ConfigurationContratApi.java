package ca.vinaitsolution.vinafoodservice.commun.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * En-tête du contrat OpenAPI (ENF-03) : ce qu'un intégrateur doit savoir avant toute opération, et que springdoc ne déduit pas du
 * code — comment s'authentifier, sous quelle forme lire une erreur et quelles limites respecter.
 */
@Configuration
public class ConfigurationContratApi {

    static final String JETON = "jeton";
    private static final String DESCRIPTION = """
            API REST de VinaFoodService (JSON, UTF-8), une par version majeure sous `/api/v1`.

            **Sécurité** — Chaque opération exige un jeton OAuth 2.0 dans l'en-tête `Authorization: Bearer`. Le tenant et les droits \
            viennent du jeton, jamais de la requête ; un objet d'un autre tenant rend 404. Seules les opérations d'ouverture de session \
            et le dépôt d'un avis de livraison signé (HMAC) se passent du jeton.

            **Erreurs** — Format `application/problem+json` (RFC 9457) : `code` stable, `erreurs` par champ, `instance` à citer au \
            soutien.

            **Limites** — Une collection rend au plus %d éléments par page (`taille`, `page`). Les routes d'ouverture de session sont \
            limitées en fréquence : au-delà, 429 et l'en-tête `Retry-After` en secondes.

            **Écritures concurrentes** — Une modification rappelle la version lue (`ETag`) dans `If-Match` : 428 si elle manque, 409 si \
            elle est dépassée.""";

    @Bean
    OpenAPI contratApi() {
        SecurityScheme porteur = new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                .description("Jeton d'accès émis par le fournisseur d'identité du client ou par la connexion locale");
        return new OpenAPI()
                .info(new Info().title("API de VinaFoodService").version("v1").description(DESCRIPTION.formatted(Pagination.TAILLE_MAXIMALE)))
                .components(new Components().addSecuritySchemes(JETON, porteur))
                .addSecurityItem(new SecurityRequirement().addList(JETON));
    }
}
