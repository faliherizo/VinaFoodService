package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Détail d'une demande pour son examen : besoin, état, demandeur, dernier message, proposition retenue, coût estimé figé à
 * l'acceptation (nul sans {@code cout.lire} sur le site ou avant l'acceptation), journal des étapes, et si le résident est avisé par
 * courriel (jamais son adresse, ADR 0171) ; une fois servie, coût de revient et imputation (nul avant le service, ADR 0176).
 */
public record DemandeTraiteurDetailReponse(UUID id, UUID siteId, UUID typeTraiteurId, LocalDate date, String heure, int personnes,
                                           String lieu, String restrictions, String remarques, String etat, String demandeur,
                                           Instant demandeeLe, String message, List<ArticleTraiteurPropose> proposition,
                                           CoutTraiteurEstime coutEstime, List<EtapeTraiteur> historique, boolean avisCourriel,
                                           CoutServiceTraiteur coutService) {

    /** Article retenu : nature ({@code METS} en portions, {@code DENREE} dans son unité), objet, nom, quantité, unité. */
    public record ArticleTraiteurPropose(String nature, UUID objetId, String nom, BigDecimal quantite, UUID uniteId) {
    }

    /** Coût estimé au cent ; partiel si un article n'est pas chiffré. */
    public record CoutTraiteurEstime(BigDecimal montant, boolean estPartiel) {
    }

    /** Étape du journal : état atteint, instant, message du chef. */
    public record EtapeTraiteur(String etat, Instant le, String message) {
    }

    /**
     * Coût de revient d'un service servi (ADR 0176) : référence de l'imputation, catégorie ({@code CONSOMMATION}, {@code ENGAGEMENT},
     * {@code AUCUNE}), instant ; montants au cent (valeur des sorties d'inventaire, forfait par personne, personnes, total), nuls
     * sans {@code cout.lire} sur le site.
     */
    public record CoutServiceTraiteur(String reference, String categorie, Instant etabliLe, BigDecimal valeurSorties,
                                      BigDecimal forfaitParPersonne, Integer personnes, BigDecimal montant) {
    }
}
