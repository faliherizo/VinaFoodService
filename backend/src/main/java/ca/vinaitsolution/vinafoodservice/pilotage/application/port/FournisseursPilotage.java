package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Map;
import java.util.UUID;

/** Noms des organisations partenaires du tenant, fournisseurs compris (couche anticorruption vers l'organisation, VF-51). */
public interface FournisseursPilotage {

    /** Au plus 200 partenaires (référentiel borné de l'organisation). */
    @ReferentielBorne
    Map<UUID, String> noms(LocataireId locataire);
}
