package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ReferenceInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RoleReference;

import java.util.List;

/** Valeurs du catalogue que le tenant désigne pour un rôle (ADR 0005) ; vide sans désignation. */
public interface ReferencesInventaire {

    @ReferentielBorne
    List<ReferenceInventaireVue> valeurs(LocataireId locataire, RoleReference role);
}
