package ca.vinaitsolution.vinafoodservice.finance.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrevisionnelSaisi;

/** Prévisionnels hebdomadaires saisis par les prestataires (EF-52) : journal en ajout seul, la saisie la plus récente fait foi. */
public interface PrevisionnelRepository {

    void inscrire(LocataireId locataire, PrevisionnelSaisi saisi);
}
