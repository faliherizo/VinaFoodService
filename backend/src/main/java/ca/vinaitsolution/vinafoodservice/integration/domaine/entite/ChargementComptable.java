package ca.vinaitsolution.vinafoodservice.integration.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.BilanChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChargementComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Declenchement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Chargement de données comptables (VF-27 ; ADR 0161) : pièce du journal en ajout seul. Un chargement réussi peut porter des lignes en
 * quarantaine ; un chargement échoué (système comptable injoignable, réponse illisible, disjoncteur ouvert) n'a rien importé et porte
 * le code stable de son échec.
 */
public record ChargementComptable(ChargementComptableId id, LocataireId locataire, Deroulement deroulement, Optional<String> echec,
                                  BilanChargement bilan) {

    /**
     * Données, déclenchement, début et fin ; complet si toutes les lignes de l'échange ont été relues, sans « depuis » (reprise de la
     * quarantaine, ADR 0169).
     */
    public record Deroulement(TypeChargement type, Declenchement declenchement, Instant debut, Instant fin, boolean complet) {

        /** Chargement des seules lignes modifiées depuis le dernier succès. */
        public Deroulement(TypeChargement type, Declenchement declenchement, Instant debut, Instant fin) {
            this(type, declenchement, debut, fin, false);
        }

        public Deroulement {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(declenchement, "declenchement");
            Objects.requireNonNull(debut, "debut");
            Objects.requireNonNull(fin, "fin");
            if (fin.isBefore(debut)) {
                throw new IllegalArgumentException("Fin avant le début");
            }
        }
    }

    public ChargementComptable {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(deroulement, "deroulement");
        Objects.requireNonNull(echec, "echec");
        Objects.requireNonNull(bilan, "bilan");
        if (echec.isPresent() && bilan.lues() > 0) {
            throw new IllegalArgumentException("Un chargement échoué n'a rien lu");
        }
    }

    public static ChargementComptable reussi(ChargementComptableId id, LocataireId locataire, Deroulement deroulement,
                                             BilanChargement bilan) {
        return new ChargementComptable(id, locataire, deroulement, Optional.empty(), bilan);
    }

    public static ChargementComptable echoue(ChargementComptableId id, LocataireId locataire, Deroulement deroulement, String code) {
        return new ChargementComptable(id, locataire, deroulement, Optional.of(code), BilanChargement.VIDE);
    }

    public boolean estReussi() {
        return echec.isEmpty();
    }
}
