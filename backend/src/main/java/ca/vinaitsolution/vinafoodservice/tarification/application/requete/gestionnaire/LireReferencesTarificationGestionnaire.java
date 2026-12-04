package ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ReferencesTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireReferencesTarificationRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ReferencesTarificationVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;

/** Listes de choix de la tarification : fournisseurs et sites du tenant (VF-03, CA-13). */
public class LireReferencesTarificationGestionnaire {

    private final ReferencesTarification references;
    private final PorteeTarification portee;

    public LireReferencesTarificationGestionnaire(ReferencesTarification references, PorteeTarification portee) {
        this.references = references;
        this.portee = portee;
    }

    @ReferentielBorne
    public ReferencesTarificationVue traiter(LireReferencesTarificationRequete requete) {
        portee.exiger(PermissionTarification.LIRE);
        return new ReferencesTarificationVue(references.fournisseurs(requete.locataire()), references.sites(requete.locataire()));
    }
}
