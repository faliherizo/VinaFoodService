package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.DenreesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.RechercherDenreesAlertesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DenreePilotageVue;

import java.util.List;
import java.util.Objects;

/** Denrées actives proposées pour un niveau critique (EF-47) : au plus 20, sur un texte de 2 à 100 caractères. */
public class RechercherDenreesAlertesGestionnaire {

    public static final String TEXTE_INVALIDE = "pilotage.alertes.texte-invalide";
    static final int MINIMUM = 2;
    static final int MAXIMUM = 100;

    private final DenreesPilotage denrees;

    public RechercherDenreesAlertesGestionnaire(DenreesPilotage denrees) {
        this.denrees = Objects.requireNonNull(denrees, "denrees");
    }

    @ReferentielBorne
    public List<DenreePilotageVue> traiter(RechercherDenreesAlertesRequete requete) {
        String texte = requete.texte().map(String::strip).orElse("");
        if (texte.length() < MINIMUM || texte.length() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("texte", TEXTE_INVALIDE);
        }
        return denrees.rechercher(requete.locataire(), texte);
    }
}
