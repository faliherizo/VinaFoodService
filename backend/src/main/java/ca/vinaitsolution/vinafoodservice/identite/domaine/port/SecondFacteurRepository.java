package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.SecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Optional;
import java.util.Set;

/** Second facteur TOTP et codes de secours (empreintes) d'une personne (ADR 0045). */
public interface SecondFacteurRepository {

    Optional<SecondFacteur> charger(LocataireId locataire, UtilisateurId utilisateur);

    /** Relu verrouillé : deux vérifications concurrentes ne peuvent pas accepter le même pas. */
    Optional<SecondFacteur> chargerPourModification(LocataireId locataire, UtilisateurId utilisateur);

    /** Ajoute ou remplace le second facteur. */
    void enregistrer(SecondFacteur facteur);

    /** Supprime le second facteur et ses codes de secours ; faux s'il n'y en avait pas. */
    boolean supprimer(LocataireId locataire, UtilisateurId utilisateur);

    /** Remplace les codes de secours par ces empreintes. */
    void remplacerCodesSecours(LocataireId locataire, UtilisateurId utilisateur, Set<String> empreintes);

    /** Consomme le code de secours de cette empreinte : vrai une seule fois. */
    boolean consommerCodeSecours(LocataireId locataire, UtilisateurId utilisateur, String empreinte);

    long compterCodesSecours(LocataireId locataire, UtilisateurId utilisateur);
}
