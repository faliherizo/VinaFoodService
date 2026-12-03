package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeInvitation;

/** Code d'invitation imprévisible et son empreinte, seule conservée. */
public interface GenerateurInvitation {

    CodeInvitation nouveau();

    /** Empreinte stable du code (SHA-256 en production). */
    String empreinte(CodeInvitation code);
}
