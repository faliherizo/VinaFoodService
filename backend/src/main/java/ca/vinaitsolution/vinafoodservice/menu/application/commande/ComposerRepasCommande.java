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

/** Nouveaux choix d'un repas du cycle, dans l'ordre servi (vide : le repas est effacé), sur la version lue du cycle. */
public record ComposerRepasCommande(LocataireId locataire, CycleId cycle, Repas repas, Optional<String> motif, VersionAgregat versionLue,
                                    Acteur auteur) {

    /** Repas visé et ses choix saisis ; un choix absent ({@code null}) est gardé à son rang pour que la validation le nomme. */
    public record Repas(int jour, UUID typeRepasId, List<UUID> choix) {

        public Repas {
            choix = Collections.unmodifiableList(new ArrayList<>(choix));
        }
    }
}
