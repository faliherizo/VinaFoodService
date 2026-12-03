package ca.vinaitsolution.vinafoodservice.locataire.application.commande;

import ca.vinaitsolution.vinafoodservice.locataire.application.commande.CreerOffreCommande.ContenuOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;

/** Modification d'une offre ; son code ne change pas (MT-10 b, règle 6). */
public record ModifierOffreCommande(OffreId offre, ContenuOffre contenu) {
}
