package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.MotifRetourVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;

/**
 * Motifs de retour du catalogue que le tenant désigne pour {@code approvisionnement.motifs-retour} (ADR 0005 : erreur, qualité,
 * substitution inadéquate, péremption… sont ses données) ; vide sans désignation.
 */
public interface ReferencesApprovisionnement {

    String MOTIFS_RETOUR = "approvisionnement.motifs-retour";

    @ReferentielBorne
    List<MotifRetourVue> motifsRetour(LocataireId locataire);
}
