package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;

/** Un transfert, lisible si l'un de ses deux sites est dans la portée de lecture. */
public record LireTransfertRequete(LocataireId locataire, TransfertId transfert) {
}
