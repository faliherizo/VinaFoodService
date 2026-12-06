package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Consommation des budgets d'un exercice (par défaut le courant), filtrée par site et prestataire, consolidée selon la fréquence. */
public record ConsulterConsommationRequete(LocataireId locataire, Optional<Integer> exercice, Filtre filtre) {

    /** Site, prestataire et fréquence (par défaut mensuelle). */
    public record Filtre(Optional<UUID> site, Optional<UUID> prestataire, Optional<String> frequence) {
    }
}
