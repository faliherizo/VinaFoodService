package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReferencesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.ReferencesReceptionRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.MotifRetourVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;

import java.util.List;

/** Motifs de retour du tenant (catalogue désigné), vides sans désignation (ADR 0005). */
public class ReferencesReceptionGestionnaire {

    private final ReferencesApprovisionnement references;

    public ReferencesReceptionGestionnaire(ReferencesApprovisionnement references) {
        this.references = references;
    }

    @ReferentielBorne
    public List<MotifRetourVue> traiter(ReferencesReceptionRequete requete) {
        return references.motifsRetour(requete.locataire());
    }
}
