package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresConnexionLocale;

import java.util.Optional;

/** Paramètres de la connexion locale : un jeu par tenant, remplacé d'un bloc. */
public interface ParametresConnexionLocaleRepository {

    void enregistrer(ParametresConnexionLocale parametres);

    Optional<ParametresConnexionLocale> charger(LocataireId locataire);
}
