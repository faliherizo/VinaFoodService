package ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Noms des revendications du jeton d'accès lues par la plateforme. */
public final class RevendicationsJeton {

    /** Tenant de la session, UUID ; établi par l'émetteur, jamais par le client. */
    public static final String LOCATAIRE = "locataire";
    /** Permissions effectives (ADR 0007) ; remplacées par la résolution côté serveur avec le module identite (MT-07). */
    public static final String PERMISSIONS = "permissions";

    /** Portée du jeton : absente pour un utilisateur de tenant, {@value #PORTEE_PLATEFORME} pour un opérateur (ADR 0011). */
    public static final String PORTEE = "portee";
    public static final String PORTEE_PLATEFORME = "plateforme";
    /** Préfixe des permissions de la console plateforme, jamais accordées à un jeton de tenant (et réciproquement). */
    public static final String PREFIXE_PLATEFORME = "plateforme.";

    /** Émetteur du jeton, vérifié. */
    public static final String EMETTEUR = "iss";

    /** Identifiant externe de la personne, établi par {@code DecodeurFournisseurs} (ADR 0036) ; jamais repris d'un autre jeton. */
    public static final String SUJET_EXTERNE = "vinafood_sujet_externe";

    /** Génération du compte local à l'ouverture de la session (ADR 0039) : un changement de mot de passe la périme. */
    public static final String GENERATION = "generation";

    /** Méthode de la session de la plateforme (ADR 0045) : {@code locale} ou {@code annuaire} ; absente = {@code locale}. */
    public static final String METHODE = "methode";

    /** Méthodes d'authentification vérifiées (RFC 8176) : {@code pwd}, et {@code otp} après le second facteur (ADR 0045). */
    public static final String METHODES_VERIFIEES = "amr";
    public static final String AMR_MOT_DE_PASSE = "pwd";
    public static final String AMR_SECOND_FACTEUR = "otp";

    /**
     * Contextes d'authentification de l'accès conditionnel Entra ({@code acrs}, ex. {@code c1}) : preuve possible du second facteur
     * d'une session fédérée (ADR 0111), recopiée du jeton vérifié du fournisseur avec {@link #METHODES_VERIFIEES}.
     */
    public static final String CONTEXTES_AUTHENTIFICATION = "acrs";

    /** Instant de l'authentification qui a ouvert la session (OIDC {@code auth_time}, secondes) : borne sa durée absolue. */
    public static final String AUTHENTIFIE_LE = "auth_time";

    /** Sujet d'une personne authentifiée sans compte : l'espace, interdit dans un sujet, exclut toute confusion avec un compte. */
    public static final String PREFIXE_NON_RATTACHE = "non rattache ";

    private RevendicationsJeton() {
    }

    /** Preuves de la session : méthodes ({@code amr}) et contextes ({@code acrs}) d'authentification vérifiés (ADR 0111). */
    public static Set<String> preuves(Jwt jeton) {
        return Stream.of(METHODES_VERIFIEES, CONTEXTES_AUTHENTIFICATION).map(jeton::getClaimAsStringList).filter(Objects::nonNull)
                .flatMap(List::stream).collect(Collectors.toUnmodifiableSet());
    }
}
