package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Nouveaux choix d'un repas du cycle, dans l'ordre servi (vide : le repas est effacé), sur la version lue du cycle. */
public record ComposerRepasCommande(LocataireId locataire, CycleId cycle, Repas repas, Optional<String> motif, VersionAgregat versionLue,
                                    Acteur auteur) {

    /** Repas visé et ses choix saisis. */
    public record Repas(int jour, UUID typeRepasId, List<UUID> choix) {

        public Repas {
            choix = List.copyOf(choix);
        }
    }
}
