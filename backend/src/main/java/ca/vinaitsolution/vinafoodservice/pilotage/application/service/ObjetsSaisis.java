package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.TypesRepasPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Données visées par les anomalies (EF-62, EF-63) : la clé d'un repas d'un site est celle de sa saisie tracée — « site|jour|type de
 * repas » —, pour que l'examen d'une anomalie retrouve l'historique de la donnée au journal des saisies ; son nom est le libellé du
 * type de repas (fr-CA de référence), à défaut sa clé.
 */
public final class ObjetsSaisis {

    static final String SEPARATEUR = "|";
    static final String LANGUE = "fr-CA";

    private final TypesRepasPilotage typesRepas;

    public ObjetsSaisis(TypesRepasPilotage typesRepas) {
        this.typesRepas = Objects.requireNonNull(typesRepas, "typesRepas");
    }

    /** Libellés des types de repas du tenant ; lus une fois par détection, au travers de {@link ReferencesDetection}. */
    public Map<UUID, String> libelles(LocataireId locataire) {
        return typesRepas.libelles(locataire, LANGUE);
    }

    public static String cleRepas(UUID site, LocalDate jour, UUID typeRepas) {
        return String.join(SEPARATEUR, site.toString(), jour.toString(), typeRepas.toString());
    }

    /** Donnée d'une saisie : nommée par le libellé de son type de repas, s'il figure dans sa clé. */
    public static Anomalie.Objet objet(NatureObjetAnomalie nature, String cle, Map<UUID, String> libelles) {
        String[] segments = cle.split("\\" + SEPARATEUR);
        String nom = Arrays.stream(segments).reduce((premier, dernier) -> dernier).flatMap(ObjetsSaisis::uuid)
                .map(libelles::get).orElse(cle);
        return new Anomalie.Objet(nature, cle, nom);
    }

    private static Optional<UUID> uuid(String texte) {
        try {
            return Optional.of(UUID.fromString(texte));
        } catch (IllegalArgumentException malForme) {
            return Optional.empty();
        }
    }
}
