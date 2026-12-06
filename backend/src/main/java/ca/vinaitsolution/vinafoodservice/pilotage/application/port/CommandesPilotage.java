package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.CommandesSitePilotageVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Décompte des commandes aux fournisseurs (couche anticorruption vers l'approvisionnement) : à valider, et envoyées dont la livraison
 * est encore attendue ; un site sans commande est absent.
 */
public interface CommandesPilotage {

    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    List<CommandesSitePilotageVue> commandes(LocataireId locataire, Set<UUID> sites, LocalDate aujourdhui);
}
