package ca.vinaitsolution.vinafoodservice.tarification.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

/**
 * Prix en vigueur des articles à une date (ADR 0112) : le dernier entré en vigueur au plus tard ce jour, et, à date égale, le
 * dernier ajouté. Un article sans prix à cette date est absent.
 */
public interface PrixEnVigueur {

    Map<ArticleId, Montant> prix(LocataireId locataire, Set<ArticleId> articles, LocalDate jour);
}
