package ca.vinaitsolution.vinafoodservice.tarification.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par la tarification aux autres modules (VF-06, coût de revient), en identifiants bruts : les fournisseurs qui
 * desservent un site à une date, et les prix en vigueur d'articles à une date (ADR 0112).
 */
public interface TarifsPublies {

    /**
     * Fournisseurs des contrats non échus au jour qui desservent ce site (UUID textuel) ; vide si aucun. Au plus
     * {@value ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne#MAXIMUM} (VF-87).
     *
     * @throws ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.FournisseursVisiblesTropNombreux au-delà (422),
     *                                                                                plutôt qu'une liste tronquée
     */
    Set<UUID> fournisseursDesservant(LocataireId locataire, String site, LocalDate jour);

    /**
     * Fournisseurs des contrats non échus au jour, regroupés par site desservi (UUID), pour tous les sites demandés (UUID textuels) en
     * une lecture (VF-81) ; un site mal formé est ignoré, un site qu'aucun contrat ne dessert est absent.
     */
    Map<UUID, Set<UUID>> fournisseursDesservantParSite(LocataireId locataire, Set<String> sites, LocalDate jour);

    /** Prix par unité de commande de chaque article qui a un prix en vigueur au jour ; un article sans prix est absent. */
    Map<UUID, BigDecimal> prixEnVigueur(LocataireId locataire, Set<UUID> articles, LocalDate jour);
}
