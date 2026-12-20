package ca.vinaitsolution.vinafoodservice.configuration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ProfilCompositionId;

/** Remplacement d'un profil du tableau de bord, préparé sur la version lue (ADR 0040). */
public record ModifierProfilCompositionCommande(LocataireId locataire, ProfilCompositionId profil, VersionAgregat versionLue,
                                                ContenuProfilCommande contenu, Acteur auteur) {
}
