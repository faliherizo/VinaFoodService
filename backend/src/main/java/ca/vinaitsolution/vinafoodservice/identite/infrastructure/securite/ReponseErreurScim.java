package ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Refus écrits par la chaîne de sécurité SCIM, avant tout contrôleur, au format RFC 7644 §3.12 que lit le client de provisionnement :
 * 401 (jeton absent ou refusé), 403 et 429 (quota du tenant). Le corps ne reprend jamais la requête ; le code stable va dans
 * {@code detail}. Écrit à la main : ces corps sont fixes et ne contiennent aucune donnée reçue.
 */
public final class ReponseErreurScim {

    static final String SCIM_JSON = "application/scim+json";
    static final String NON_AUTHENTIFIE = "identite.scim.non-authentifie";
    static final String REFUSE = "identite.scim.refuse";
    static final String TROP_DE_REQUETES = "identite.scim.trop-de-requetes";

    private ReponseErreurScim() {
    }

    /** 401 avec le défi porteur de RFC 6750 : le client sait qu'il lui faut le jeton SCIM du tenant. */
    public static void nonAuthentifie(HttpServletResponse reponse) throws IOException {
        reponse.setHeader("WWW-Authenticate", "Bearer realm=\"scim\"");
        ecrire(reponse, HttpServletResponse.SC_UNAUTHORIZED, NON_AUTHENTIFIE);
    }

    public static void refuse(HttpServletResponse reponse) throws IOException {
        ecrire(reponse, HttpServletResponse.SC_FORBIDDEN, REFUSE);
    }

    /** 429 avec {@code Retry-After} en secondes entières, arrondi au-dessus : Entra attend ce délai avant de reprendre. */
    public static void tropDeRequetes(HttpServletResponse reponse, long secondes) throws IOException {
        reponse.setHeader("Retry-After", String.valueOf(Math.max(1, secondes)));
        ecrire(reponse, 429, TROP_DE_REQUETES);
    }

    private static void ecrire(HttpServletResponse reponse, int statut, String code) throws IOException {
        reponse.setStatus(statut);
        reponse.setContentType(SCIM_JSON);
        reponse.setCharacterEncoding(StandardCharsets.UTF_8.name());
        reponse.getWriter().write("{\"schemas\":[\"urn:ietf:params:scim:api:messages:2.0:Error\"],\"status\":\"" + statut
                + "\",\"detail\":\"" + code + "\"}");
    }
}
