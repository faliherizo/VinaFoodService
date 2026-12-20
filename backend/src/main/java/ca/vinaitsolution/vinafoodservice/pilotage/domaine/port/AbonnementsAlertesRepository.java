package ca.vinaitsolution.vinafoodservice.pilotage.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.AbonnementAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Abonne;

import java.time.Instant;
import java.util.List;

/** Abonnements aux alertes du tenant (VF-50) : un abonnement par personne ou par rôle, remplacé en entier. */
public interface AbonnementsAlertesRepository {

    /** Cibles lues au plus par passage d'émission, tous abonnés confondus. */
    int CIBLES_LUES_MAX = 10_000;

    /** Abonnement de cet abonné ; sans cible s'il n'en a aucun. */
    AbonnementAlertes charger(LocataireId locataire, Abonne abonne);

    /** Remplace toutes les cibles de l'abonné (aucune : il est désabonné). */
    void remplacer(AbonnementAlertes abonnement, Acteur auteur, Instant le);

    /** Abonnements non vides du tenant, au plus {@value #CIBLES_LUES_MAX} cibles en tout. */
    List<AbonnementAlertes> tous(LocataireId locataire);
}
