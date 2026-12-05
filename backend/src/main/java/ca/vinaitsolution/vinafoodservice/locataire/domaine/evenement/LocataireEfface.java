package ca.vinaitsolution.vinafoodservice.locataire.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/**
 * Les données du tenant viennent d'être détruites en base (ADR 0017), dans la transaction de la destruction : chaque module qui
 * garde des données hors de la base (binaires des photographies, par exemple) les retire. Un échec annule la destruction, qui peut
 * être reprise. Le retrait précède la validation : si elle échoue ensuite, les lignes restent sans leurs binaires jusqu'à la reprise
 * de la destruction (tenant déjà suspendu, sans lecteur) ; chaque retrait est sans effet sur ce qui n'existe plus.
 */
public record LocataireEfface(LocataireId locataire) implements EvenementDomaine {
}
