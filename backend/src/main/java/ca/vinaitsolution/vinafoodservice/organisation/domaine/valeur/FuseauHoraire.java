package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.List;

/**
 * Fuseau horaire IANA d'un site (ex. {@code America/Toronto}) : les heures de service, les cédules et les livraisons s'y
 * expriment. Les décalages fixes ({@code +05:00}, {@code UTC}, {@code Etc/GMT+5}, {@code SystemV/EST5}) sont refusés : ils
 * ignorent l'heure avancée. L'identifiant est gardé tel que saisi (un lien IANA comme {@code America/Montreal} n'est pas résolu).
 */
public record FuseauHoraire(String valeur) {

    static final String INVALIDE = "organisation.fuseau-invalide";
    private static final List<String> DECALAGES_FIXES = List.of("Etc/", "SystemV/");

    public FuseauHoraire {
        valeur = valide(valeur);
    }

    public ZoneId zone() {
        return ZoneId.of(valeur);
    }

    private static String valide(String texte) {
        if (texte == null || !texte.contains("/") || DECALAGES_FIXES.stream().anyMatch(texte::startsWith)) {
            throw ValidationEchouee.surLeChamp("fuseau", INVALIDE);
        }
        try {
            return ZoneId.of(texte).getId();
        } catch (DateTimeException inconnu) {
            throw ValidationEchouee.surLeChamp("fuseau", INVALIDE);
        }
    }
}
