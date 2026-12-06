package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Issue du chargement d'une liste reçue par API (VF-03 : même contrôle) : liste, état, lignes, en quarantaine, en erreur. */
public record ListePrixAppliqueeVue(UUID liste, String etat, int lignes, int enQuarantaine, int enErreur) {

    public ListePrixAppliqueeVue {
        Objects.requireNonNull(liste, "liste");
        Objects.requireNonNull(etat, "etat");
    }
}
