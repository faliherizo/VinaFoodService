package ca.vinaitsolution.vinafoodservice.integration.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ListeHotesAutorises;

/** Hôtes autorisés des connecteurs du tenant (SSRF, ADR 0157). */
public interface ListeHotesAutorisesRepository {

    /** La liste du tenant ; vide en version 0 s'il n'en a jamais défini. */
    ListeHotesAutorises charger(LocataireId locataire);

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sur une version périmée */
    void enregistrer(ListeHotesAutorises liste, VersionAgregat versionLue);
}
