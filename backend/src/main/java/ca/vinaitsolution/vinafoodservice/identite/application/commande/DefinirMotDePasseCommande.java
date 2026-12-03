package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.JetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;

/** Nouveau mot de passe défini par le lien reçu (DV-4.6, DV-4.7). Jamais journalisée (porte deux secrets). */
public record DefinirMotDePasseCommande(CodeOrganisation organisation, JetonReinitialisation jeton, MotDePasse motDePasse) {
}
