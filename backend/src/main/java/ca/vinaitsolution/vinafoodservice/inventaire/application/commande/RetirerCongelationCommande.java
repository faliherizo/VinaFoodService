package ca.vinaitsolution.vinafoodservice.inventaire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CongelationId;

import java.math.BigDecimal;
import java.util.Optional;

/** Sortie du congélateur d'une partie d'un surplus congelé (EF-44), en portions. */
public record RetirerCongelationCommande(LocataireId locataire, CongelationId congelation, Optional<BigDecimal> quantite, Acteur auteur) {
}
