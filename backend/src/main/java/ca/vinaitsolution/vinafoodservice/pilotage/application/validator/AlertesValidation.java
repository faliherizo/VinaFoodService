package ca.vinaitsolution.vinafoodservice.pilotage.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.util.Arrays;
import java.util.Optional;

/** Filtres et états saisis des alertes (EF-47) : des valeurs des énumérations du logiciel, sinon 400 sur le champ. */
public final class AlertesValidation {

    public static final String TYPE_INVALIDE = "pilotage.alertes.type-invalide";
    public static final String GRAVITE_INVALIDE = "pilotage.alertes.gravite-invalide";
    public static final String ETAT_INVALIDE = "pilotage.alerte.etat-invalide";

    private AlertesValidation() {
    }

    /** @throws ValidationEchouee si le type n'est pas un type d'alerte du logiciel */
    public static TypeAlerte type(String champ, String saisi) {
        return TypeAlerte.parNom(saisi).orElseThrow(() -> ValidationEchouee.surLeChamp(champ, TYPE_INVALIDE));
    }

    /** @throws ValidationEchouee si la gravité est inconnue */
    public static Optional<GraviteAlerte> gravite(Optional<String> saisie) {
        return saisie.map(texte -> Arrays.stream(GraviteAlerte.values()).filter(gravite -> gravite.name().equals(texte)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("gravite", GRAVITE_INVALIDE)));
    }

    /** @throws ValidationEchouee si l'état est inconnu */
    public static Optional<EtatAlerte> etat(Optional<String> saisi) {
        return saisi.map(texte -> Arrays.stream(EtatAlerte.values()).filter(etat -> etat.name().equals(texte)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("etat", ETAT_INVALIDE)));
    }
}
