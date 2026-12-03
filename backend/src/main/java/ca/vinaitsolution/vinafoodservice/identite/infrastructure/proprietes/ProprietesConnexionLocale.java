package ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Objects;

/**
 * Connexion locale (VM-02) : adresse publique du client Web (base du lien de réinitialisation), calculs Argon2id simultanés et attente
 * d'un permis, quotas de débit des routes anonymes (par couple origine–identifiant, par origine, par organisation) et des liens émis
 * par compte, et des ressaisies du mot de passe d'une personne connectée (VM-06b : 10 par quart d'heure par défaut).
 */
@ConfigurationProperties("vinafood.connexion-locale")
public record ProprietesConnexionLocale(String adresseApplication, Integer calculsSimultanes, Duration attenteCalcul, Quota parOrigine,
                                        Quota parOrigineIdentifiant, Quota parOrganisation, Quota liensParCompte,
                                        Quota reauthentifications) {

    public ProprietesConnexionLocale {
        adresseApplication = Objects.requireNonNullElse(adresseApplication, "").replaceAll("/+$", "");
        calculsSimultanes = Objects.requireNonNullElse(calculsSimultanes, 8);
        attenteCalcul = Objects.requireNonNullElse(attenteCalcul, Duration.ofMillis(200));
        parOrigine = Objects.requireNonNullElse(parOrigine, new Quota(300, Duration.ofMinutes(1)));
        parOrigineIdentifiant = Objects.requireNonNullElse(parOrigineIdentifiant, new Quota(10, Duration.ofMinutes(1)));
        parOrganisation = Objects.requireNonNullElse(parOrganisation, new Quota(3000, Duration.ofMinutes(1)));
        liensParCompte = Objects.requireNonNullElse(liensParCompte, new Quota(5, Duration.ofHours(1)));
        reauthentifications = Objects.requireNonNullElse(reauthentifications, new Quota(10, Duration.ofMinutes(15)));
    }

    /** Adresse seule ; le reste par défaut. */
    public static ProprietesConnexionLocale avecAdresse(String adresseApplication) {
        return new ProprietesConnexionLocale(adresseApplication, null, null, null, null, null, null, null);
    }

    /** Demandes permises dans une fenêtre glissante. */
    public record Quota(int maximum, Duration fenetre) {
    }
}
