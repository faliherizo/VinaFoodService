package ca.vinaitsolution.vinafoodservice.traiteur.application.service;

import ca.vinaitsolution.vinafoodservice.traiteur.application.port.SortiesInventaireTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.CoutService;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ImputationTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.ServiceTraiteurChiffre;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.CoutsServiceRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ImputationTraiteurRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Chiffre un service servi (ADR 0176), dans sa transaction et après la sortie d'inventaire : valeur des sorties de la demande lue de
 * l'inventaire, forfait du type et catégorie du tenant ; le coût est consigné une fois par demande. L'événement d'imputation n'est
 * rendu que pour un coût qui vient d'être consigné et une catégorie qui impute.
 */
public record ChiffrageService(SortiesInventaireTraiteur sorties, ImputationTraiteurRepository imputations, CoutsServiceRepository couts) {

    public ChiffrageService {
        Objects.requireNonNull(sorties, "sorties");
        Objects.requireNonNull(imputations, "imputations");
        Objects.requireNonNull(couts, "couts");
    }

    public Optional<ServiceTraiteurChiffre> chiffrer(DemandeTraiteur servie, Instant le) {
        DemandeTraiteur.Identite identite = servie.identite();
        int articles = servie.acceptation().map(retenue -> retenue.proposition().articles().size()).orElse(0);
        BigDecimal valeur = sorties.valeur(identite.locataire(), identite.site(), identite.id(), articles);
        ImputationTraiteur.Reglages tarif = imputations.charger(identite.locataire())
                .orElseGet(() -> ImputationTraiteur.parDefaut(identite.locataire())).reglages();
        CoutService cout = CoutService.etablir(servie, valeur, tarif, le);
        if (!couts.consigner(cout)) {
            return Optional.empty();
        }
        return cout.imputation();
    }
}
