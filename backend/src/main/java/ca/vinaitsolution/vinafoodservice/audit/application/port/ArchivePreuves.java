package ca.vinaitsolution.vinafoodservice.audit.application.port;

import ca.vinaitsolution.vinafoodservice.audit.application.vue.DossierPreuvesVue;

/** Assemble le dossier de preuves en archive : une pièce par fichier et un manifeste d'empreintes. */
public interface ArchivePreuves {

    byte[] assembler(DossierPreuvesVue dossier);
}
