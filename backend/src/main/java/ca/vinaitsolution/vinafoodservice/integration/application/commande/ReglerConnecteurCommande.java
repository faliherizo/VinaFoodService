package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;

import java.util.List;
import java.util.Optional;

/** Réglage du connecteur d'un fournisseur, tel que saisi, sur la version lue (0 : jamais réglé). */
public record ReglerConnecteurCommande(LocataireId locataire, FournisseurId fournisseur, Saisie saisie, VersionAgregat versionLue,
                                       Acteur auteur) {

    /** Protocole, adresse, nom du secret, échanges assurés, fréquence (heures) et activation, tels que reçus. */
    public record Saisie(Optional<String> protocole, Optional<String> adresse, Optional<String> secret, List<String> capacites,
                         Optional<Integer> frequenceHeures, boolean actif) {

        public Saisie {
            capacites = capacites == null ? List.of() : List.copyOf(capacites);
        }
    }
}
