package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;

/** Journal des accès en ajout seul (10_securite §4, ADR 0045). */
public interface JournalAcces {

    void consigner(EvenementAcces evenement);
}
