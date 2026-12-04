package ca.vinaitsolution.vinafoodservice.catalogue.application.commande;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

/** Retrait d'un article d'une denrée, demandé sur la version {@code versionLue}. */
public record RetirerArticleCommande(LocataireId locataire, DenreeId denree, ArticleId article, VersionAgregat versionLue,
                                     Acteur auteur) {
}
