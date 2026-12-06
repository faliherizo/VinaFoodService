package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;

/** Réglage d'un type d'alerte par le tenant (EF-47) : activé ou non, et son seuil, dans les bornes du type. */
public record ReglageAlerte(TypeAlerte type, boolean estActif, int seuil) {

    public static final String SEUIL_INVALIDE = "pilotage.alertes.seuil-invalide";

    /** @throws ValidationEchouee si le seuil sort des bornes du type */
    public ReglageAlerte {
        Objects.requireNonNull(type, "type");
        if (!type.bornes().admet(seuil)) {
            throw ValidationEchouee.surLeChamp("seuil", SEUIL_INVALIDE);
        }
    }
}
