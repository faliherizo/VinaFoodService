package ca.vinaitsolution.vinafoodservice.referentiel.application.critere;

import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Lecture des valeurs ou des correspondances d'un catalogue : sans {@code enVigueurLe}, tout l'historique ; « en vigueur »
 * de chaque élément est évaluée au jour {@code aujourdhui}.
 */
public record CriteresLectureCatalogue(CatalogueId catalogue, Optional<LocalDate> enVigueurLe, LocalDate aujourdhui) {

    public CriteresLectureCatalogue {
        Objects.requireNonNull(catalogue, "catalogue");
        Objects.requireNonNull(enVigueurLe, "enVigueurLe");
        Objects.requireNonNull(aujourdhui, "aujourdhui");
    }
}
