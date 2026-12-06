package ca.vinaitsolution.vinafoodservice.synchronisation.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.UUID;

/** Données d'un site à télécharger sur la tablette (VF-15). */
public record LirePaquetSiteRequete(LocataireId locataire, UUID siteId) {

    public LirePaquetSiteRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(siteId, "siteId");
    }
}
