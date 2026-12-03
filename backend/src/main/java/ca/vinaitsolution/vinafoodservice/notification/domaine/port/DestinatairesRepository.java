package ca.vinaitsolution.vinafoodservice.notification.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Destinataires;

/** Destinataires du tenant : une désignation par tenant, aucune par défaut. */
public interface DestinatairesRepository {

    Destinataires charger(LocataireId locataire);

    void enregistrer(Destinataires destinataires);
}
