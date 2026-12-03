package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.enregistrement;

import java.util.Map;
import java.util.UUID;

/** Forme persistée d'une ligne de {@code referentiel.type_identifiant} (colonnes nulles en {@code null}). */
public record TypeIdentifiantEnregistrement(UUID id, UUID locataireId, String code, Map<String, String> libelles,
                                            String portee, String algorithmeValidation, String parametreValidation,
                                            String sensibilite, int caracteresVisibles, boolean estUnique,
                                            boolean exigeMotifDemasquage, boolean estActif,
                                            String justificationActivation) {

    public TypeIdentifiantEnregistrement {
        libelles = Map.copyOf(libelles);
    }
}
