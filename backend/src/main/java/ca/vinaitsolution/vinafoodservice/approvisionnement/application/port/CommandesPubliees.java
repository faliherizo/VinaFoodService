package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandesSitePublieesVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié aux autres modules (VF-25, tableaux de bord) : par site, les commandes soumises à la validation et les commandes
 * envoyées dont la livraison est prévue à partir d'aujourd'hui (encore attendues, ADR 0122). Un site sans telle commande est absent.
 * Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
 */
public interface CommandesPubliees {

    /** Au plus {@value #SITES_MAX} sites par lecture. */
    int SITES_MAX = 200;

    /** @throws IllegalArgumentException au-delà de {@value #SITES_MAX} sites (jamais une liste tronquée) */
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    List<CommandesSitePublieesVue> decomptes(LocataireId locataire, Set<UUID> sites, LocalDate aujourdhui);
}
