package ca.vinaitsolution.vinafoodservice.portabilite.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.io.OutputStream;

/** Archive complète du tenant (ADR 0016), écrite en flux : un CSV par table et un manifeste d'empreintes. */
public interface ArchiveTenant {

    void ecrire(LocataireId locataire, OutputStream sortie);
}
