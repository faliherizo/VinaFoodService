package ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ParametresInventaireLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.LireParametresInventaireRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ParametresInventaireVue;

/** Paramètres de l'inventaire du tenant ; ceux par défaut (version 0) s'ils n'ont jamais été enregistrés. */
public class LireParametresInventaireGestionnaire {

    private final ParametresInventaireLecture parametres;

    public LireParametresInventaireGestionnaire(ParametresInventaireLecture parametres) {
        this.parametres = parametres;
    }

    @ReferentielBorne
    public ParametresInventaireVue traiter(LireParametresInventaireRequete requete) {
        return parametres.parametres(requete.locataire()).orElse(LecturesInventaire.PAR_DEFAUT);
    }
}
