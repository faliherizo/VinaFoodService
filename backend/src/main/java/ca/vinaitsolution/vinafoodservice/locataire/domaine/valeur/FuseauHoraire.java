package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.DateTimeException;
import java.time.ZoneId;

/** Fuseau horaire IANA du tenant (ex. {@code America/Toronto}) : les dates « du jour » s'y évaluent. */
public record FuseauHoraire(String valeur) {

    static final String INVALIDE = "locataire.fuseau-invalide";

    public FuseauHoraire {
        if (valeur == null || !valeur.contains("/") || !estConnu(valeur)) {
            throw ValidationEchouee.surLeChamp("fuseauHoraire", INVALIDE);
        }
    }

    private static boolean estConnu(String valeur) {
        try {
            return ZoneId.of(valeur).getId().equals(valeur);
        } catch (DateTimeException exception) {
            return false;
        }
    }
}
