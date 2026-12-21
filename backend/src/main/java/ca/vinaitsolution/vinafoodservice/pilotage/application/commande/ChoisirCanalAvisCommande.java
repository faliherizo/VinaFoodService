package ca.vinaitsolution.vinafoodservice.pilotage.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/**
 * Canal de mes avis d'alertes (VF-59) : courriel ou non, consentement explicite coché, langue du courriel ({@code fr-CA},
 * {@code en-CA} ; nulle : fr-CA). Les champs viennent du corps tels quels ; la personne est celle de la session.
 */
public record ChoisirCanalAvisCommande(LocataireId locataire, Acteur personne, Choix choix) {

    /** Choix saisis ; un champ absent est nul. */
    public record Choix(Boolean courriel, Boolean consentement, String langue) {
    }

    public ChoisirCanalAvisCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(personne, "personne");
        Objects.requireNonNull(choix, "choix");
    }
}
