package ca.vinaitsolution.vinafoodservice.audit.application.commande;

import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TraceSaisie;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Trace d'une saisie opérationnelle réussie, à ajouter au journal des saisies du tenant (EF-62). */
public record TracerSaisieCommande(LocataireId locataire, TraceSaisie trace) {

    public TracerSaisieCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(trace, "trace");
    }
}
