package ca.vinaitsolution.vinafoodservice.commun.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Objects;

/**
 * Sessions par compte local (ADR 0039) : émetteur et audience propres, durée, clé privée RSA (PKCS#8, PEM) fournie par le coffre.
 * Clé absente : une paire éphémère est générée au démarrage (une seule instance ; sessions fermées au redémarrage).
 */
@ConfigurationProperties("vinafood.securite.session-locale")
public record ProprietesSessionLocale(String emetteur, String audience, Duration duree, String clePrivee) {

    public static final String EMETTEUR_DEFAUT = "urn:vinafood:session-locale";
    public static final String AUDIENCE_DEFAUT = "vinafood-api";
    /**
     * Un URN n'a pas d'hôte : la politique d'adresse des fournisseurs d'identité (HTTPS, hôte public) refuse de l'inscrire, si bien
     * qu'aucun fournisseur d'un tenant ne peut porter l'émetteur des sessions locales (ADR 0039).
     */
    public static final String PREFIXE_RESERVE = "urn:vinafood:";

    public ProprietesSessionLocale {
        emetteur = estVide(emetteur) ? EMETTEUR_DEFAUT : emetteur;
        if (!emetteur.startsWith(PREFIXE_RESERVE)) {
            throw new IllegalArgumentException("l'émetteur des sessions locales doit commencer par " + PREFIXE_RESERVE);
        }
        audience = estVide(audience) ? AUDIENCE_DEFAUT : audience;
        duree = Objects.requireNonNullElse(duree, Duration.ofHours(8));
        clePrivee = Objects.requireNonNullElse(clePrivee, "");
    }

    private static boolean estVide(String valeur) {
        return valeur == null || valeur.isBlank();
    }

    @Override
    public String toString() {
        return "ProprietesSessionLocale[emetteur=" + emetteur + ", audience=" + audience + ", duree=" + duree + ", clePrivee=***]";
    }
}
