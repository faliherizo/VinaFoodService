package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Décision de la gestion de contrats sur un cycle soumis : approbation, ou retour avec un commentaire général, des commentaires par
 * cellule (VF-90), ou les deux.
 */
public record DeciderCycleCommande(LocataireId locataire, CycleId cycle, Decision decision, VersionAgregat versionLue, Acteur auteur) {

    /** Approbation, ou retour, son commentaire général et ses commentaires par cellule (au moins l'un des deux). */
    public record Decision(boolean estApprobation, Optional<String> commentaire, List<CelluleSaisie> cellules) {

        public Decision {
            cellules = Collections.unmodifiableList(new ArrayList<>(cellules));
        }

        public static Decision approbation() {
            return new Decision(true, Optional.empty(), List.of());
        }

        public static Decision retour(Optional<String> commentaire) {
            return retour(commentaire, List.of());
        }

        public static Decision retour(Optional<String> commentaire, List<CelluleSaisie> cellules) {
            return new Decision(false, commentaire, cellules);
        }
    }

    /**
     * Commentaire d'une cellule (repas d'un jour du cycle), tel que saisi ; un élément absent ({@code null}) est gardé pour que la
     * validation le nomme.
     */
    public record CelluleSaisie(Integer jour, UUID typeRepasId, String commentaire) {
    }
}
