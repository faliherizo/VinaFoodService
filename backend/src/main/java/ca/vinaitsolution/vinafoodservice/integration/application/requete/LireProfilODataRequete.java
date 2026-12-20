package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Profil OData du connecteur comptable du tenant (VF-47). */
public record LireProfilODataRequete(LocataireId locataire) {

    public LireProfilODataRequete {
        Objects.requireNonNull(locataire, "locataire");
    }
}
