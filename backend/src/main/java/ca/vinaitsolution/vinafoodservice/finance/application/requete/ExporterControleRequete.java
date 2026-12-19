package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;

/** Export CSV du contrôle d'une semaine ISO (VF-41, EF-43) : même filtre que l'écran, en-têtes dans la langue demandée. */
public record ExporterControleRequete(LocataireId locataire, Optional<String> semaine, ControlerSemaineRequete.Filtre filtre,
                                      String langue) {

    public ExporterControleRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(semaine, "semaine");
        Objects.requireNonNull(filtre, "filtre");
        Objects.requireNonNull(langue, "langue");
    }
}
