package ca.vinaitsolution.vinafoodservice.commun.application.port;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

/**
 * Session de la requête en cours : instant de l'authentification qui l'a ouverte, s'il est connu (ASVS V3.3.2) ; méthode d'une
 * session de la plateforme ({@code locale} ou {@code annuaire}) et second facteur vérifié (ADR 0045).
 */
public interface ContexteSession {

    Optional<Instant> authentifieLe();

    /** Méthode de la session de la plateforme ; absente du jeton : {@code locale} (sessions émises avant ADR 0045). */
    String methode();

    /** Le second facteur a-t-il été vérifié à l'ouverture de la session ({@code amr} contient {@code otp}) ? */
    boolean avecSecondFacteur();

    /** Méthodes ({@code amr}) et contextes ({@code acrs}) d'authentification vérifiés de la session (ADR 0111). */
    Set<String> preuves();

    /** Expiration du jeton de la requête ({@code exp}), si le jeton la porte : borne les flux ouverts par la session (ADR 0194). */
    Optional<Instant> expireLe();
}
