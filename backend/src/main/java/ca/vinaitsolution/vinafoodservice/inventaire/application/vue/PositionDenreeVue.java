package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.AlerteStock;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Position d'une denrée au site (EF-33, EF-31) : théorique, valeur, coût moyen, dernier compte et son écart, alerte écrite. */
public record PositionDenreeVue(UUID denreeId, String code, String nom, UUID unitePrincipaleId, BigDecimal theorique, BigDecimal valeur,
                                BigDecimal coutUnitaire, Optional<ComptageConstate> dernierComptage, Optional<AlerteStock> alerte) {

    /** Compte de la dernière prise terminée et l'écart constaté au théorique d'alors. */
    public record ComptageConstate(BigDecimal quantite, Instant le, BigDecimal ecart, Optional<BigDecimal> ecartPourcentage,
                                   boolean estHorsSeuil) {
    }
}
