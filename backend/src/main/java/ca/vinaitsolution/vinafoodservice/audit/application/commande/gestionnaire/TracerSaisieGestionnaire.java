package ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.audit.application.commande.TracerSaisieCommande;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.TracesSaisiesRepository;

import java.util.Objects;

/** Ajoute la trace d'une saisie au journal des saisies (EF-62, ADR 0156), dans la transaction de la saisie elle-même. */
public class TracerSaisieGestionnaire {

    private final TracesSaisiesRepository traces;

    public TracerSaisieGestionnaire(TracesSaisiesRepository traces) {
        this.traces = Objects.requireNonNull(traces, "traces");
    }

    public void traiter(TracerSaisieCommande commande) {
        traces.ajouter(commande.locataire(), commande.trace());
    }
}
