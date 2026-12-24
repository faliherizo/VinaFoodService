package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.AppartenanceVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CibleAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Appartenances datées des utilisateurs du tenant (ADR 0201) ; aucune en vigueur : aucun accès. */
public interface AppartenanceOrganisationLecture {

    /** Au plus 200 périodes de l'utilisateur, la plus récente d'abord ; vide pour un utilisateur d'un autre tenant. */
    @ReferentielBorne
    List<AppartenanceVue> historique(LocataireId locataire, UtilisateurId utilisateur);

    /** Organisation de l'utilisateur de ce sujet en vigueur ce jour (début inclus, fin exclue) ; lue à chaque requête, jamais du jeton. */
    Optional<CibleAppartenance> cibleDuSujet(LocataireId locataire, String sujet, LocalDate jour);
}
