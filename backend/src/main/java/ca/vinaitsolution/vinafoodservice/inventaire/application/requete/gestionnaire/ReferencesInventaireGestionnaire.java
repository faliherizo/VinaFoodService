package ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ReferencesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.ReferencesInventaireRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ReferencesInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RoleReference;

/** Motifs d'ajustement, périodicités et unités du tenant (catalogues désignés, ADR 0005). */
public class ReferencesInventaireGestionnaire {

    private final ReferencesInventaire references;

    public ReferencesInventaireGestionnaire(ReferencesInventaire references) {
        this.references = references;
    }

    @ReferentielBorne
    public ReferencesInventaireVue traiter(ReferencesInventaireRequete requete) {
        return new ReferencesInventaireVue(references.valeurs(requete.locataire(), RoleReference.MOTIFS_AJUSTEMENT),
                references.valeurs(requete.locataire(), RoleReference.PERIODICITES),
                references.valeurs(requete.locataire(), RoleReference.UNITES));
    }
}
