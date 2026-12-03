package ca.vinaitsolution.vinafoodservice.referentiel.application.port;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Gabarits de référentiels proposés à un tenant neuf (VF-00b, ADR 0106) : des types de catalogues et leurs valeurs initiales,
 * que le tenant modifie ensuite. Le code ne contient aucune de ces valeurs (ADR 0005).
 */
public interface GabaritsReferentiels {

    Optional<Gabarit> charger(String code);

    /** Gabarit nommé et versionné. */
    record Gabarit(String code, int version, List<CatalogueGabarit> catalogues) {

        public Gabarit {
            catalogues = List.copyOf(catalogues);
        }
    }

    /** Type de référentiel, devenu catalogue du tenant. */
    record CatalogueGabarit(String code, Map<String, String> libelles, List<ValeurGabarit> valeurs) {

        public CatalogueGabarit {
            libelles = Map.copyOf(libelles);
            valeurs = List.copyOf(valeurs);
        }
    }

    /** Valeur initiale d'un type, dans l'ordre du gabarit. */
    record ValeurGabarit(String code, Map<String, String> libelles) {

        public ValeurGabarit {
            libelles = Map.copyOf(libelles);
        }
    }
}
