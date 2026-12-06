package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Fournisseurs du tenant auxquels un connecteur peut être réglé. */
public record ListerFournisseursConnectablesRequete(LocataireId locataire) {

    public ListerFournisseursConnectablesRequete {
        Objects.requireNonNull(locataire, "locataire");
    }
}
