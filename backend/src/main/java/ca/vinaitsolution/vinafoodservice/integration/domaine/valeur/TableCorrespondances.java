package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondanceAbsente;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Correspondances du tenant lues en une fois pour un échange (VF-27) : un code se traduit dans les deux sens. Un code inconnu ne se
 * devine jamais : il lève {@link CorrespondanceAbsente}, ce qui met la ligne en quarantaine (entrant) ou fait échouer l'envoi (sortant).
 */
public record TableCorrespondances(List<Correspondance> correspondances) {

    /** Au plus ce nombre de correspondances par tenant : la table tient en mémoire le temps d'un échange. */
    public static final int MAXIMUM = 5_000;

    public TableCorrespondances {
        correspondances = List.copyOf(correspondances);
        if (correspondances.size() > MAXIMUM) {
            throw new IllegalArgumentException("Trop de correspondances");
        }
    }

    /** Identifiant interne désigné par ce code. @throws CorrespondanceAbsente si le code manque ou n'a pas de correspondance */
    public UUID interne(TypeCorrespondance type, String code) {
        return correspondances.stream().filter(correspondance -> correspondance.type() == type
                        && correspondance.code().valeur().equals(code))
                .map(Correspondance::interne).findFirst().orElseThrow(() -> new CorrespondanceAbsente(type.absence()));
    }

    /** Code qui désigne cet identifiant interne. @throws CorrespondanceAbsente si l'identifiant n'a pas de correspondance */
    public String externe(TypeCorrespondance type, UUID interne) {
        Objects.requireNonNull(interne, "interne");
        return correspondances.stream().filter(correspondance -> correspondance.type() == type
                        && correspondance.interne().equals(interne))
                .map(correspondance -> correspondance.code().valeur()).findFirst().orElseThrow(() -> new CorrespondanceAbsente(type.absence()));
    }
}
