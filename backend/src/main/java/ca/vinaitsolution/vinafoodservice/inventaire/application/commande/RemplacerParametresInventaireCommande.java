package ca.vinaitsolution.vinafoodservice.inventaire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Optional;

/** Nouveaux paramètres de l'inventaire du tenant, sur la version lue (0 : jamais enregistrés). */
public record RemplacerParametresInventaireCommande(LocataireId locataire, Optional<Integer> seuilEcart, Optional<Boolean> comptageAveugle,
                                                   VersionAgregat versionLue, Acteur auteur) {
}
