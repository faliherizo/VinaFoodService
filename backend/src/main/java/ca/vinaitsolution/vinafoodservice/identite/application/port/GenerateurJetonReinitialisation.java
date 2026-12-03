package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.JetonReinitialisation;

/** Jeton imprévisible du lien de réinitialisation et son empreinte, seule conservée. */
public interface GenerateurJetonReinitialisation {

    JetonReinitialisation nouveau();

    /** Empreinte stable du jeton (SHA-256 en production). */
    String empreinte(JetonReinitialisation jeton);
}
