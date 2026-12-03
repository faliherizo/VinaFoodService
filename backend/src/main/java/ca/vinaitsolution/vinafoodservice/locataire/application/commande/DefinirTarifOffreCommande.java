package ca.vinaitsolution.vinafoodservice.locataire.application.commande;

import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;

import java.math.BigDecimal;
import java.util.Map;

/** Tarif d'une offre (MT-10 c, règle 1) : abonnement, licence en sus, prix par module optionnel. */
public record DefinirTarifOffreCommande(OffreId offre, BigDecimal abonnement, BigDecimal licenceEnSus, Map<String, BigDecimal> modules) {

    public DefinirTarifOffreCommande {
        modules = modules == null ? Map.of() : Map.copyOf(modules);
    }
}
