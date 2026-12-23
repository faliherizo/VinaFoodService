package ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/**
 * Export d'anomalies qui dépasse sa borne de lignes (VF-83) : refus explicite, jamais un fichier tronqué (normes §5) ; l'utilisateur
 * restreint le site, le type, l'état ou le premier jour.
 */
public class ExportAnomaliesTropVaste extends RegleMetierViolee {

    public static final String CODE = "pilotage.anomalies.export-trop-vaste";

    public ExportAnomaliesTropVaste() {
        super(CODE);
    }
}
