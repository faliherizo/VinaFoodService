package ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.TraiterAnomalieCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.HorodatageTraitement;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.AnomaliesValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.AnomalieIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.TraitementsAnomaliesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PermissionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TraitementAnomalie;

import java.util.Objects;
import java.util.Optional;

/**
 * Traite une anomalie (EF-63) : prise en charge, justifiée ou exclue des calculs avec un motif, en ajout seul. Seule une anomalie
 * que l'utilisateur lit sur les jours examinables, à un site où il détient {@code pilotage.anomalies.traiter}, se traite.
 */
public class TraiterAnomalieGestionnaire {

    public static final String CHAMP_REQUIS = "pilotage.anomalie.champ-requis";

    private final CalculAnomalies calcul;
    private final TraitementsAnomaliesRepository traitements;
    private final PorteeUtilisateur portee;
    private final HorodatageTraitement horodatage;

    public TraiterAnomalieGestionnaire(CalculAnomalies calcul, TraitementsAnomaliesRepository traitements, PorteeUtilisateur portee,
                                       HorodatageTraitement horodatage) {
        this.calcul = Objects.requireNonNull(calcul, "calcul");
        this.traitements = Objects.requireNonNull(traitements, "traitements");
        this.portee = Objects.requireNonNull(portee, "portee");
        this.horodatage = Objects.requireNonNull(horodatage, "horodatage");
    }

    /**
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee           sur la décision ou le motif
     * @throws ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable si le site n'est pas lisible
     * @throws AnomalieIntrouvable si aucune anomalie lisible et traitable ne porte cette clé
     */
    public void traiter(TraiterAnomalieCommande commande) {
        TraitementAnomalie traitement = traitement(commande);
        TraitementAnomalie.Cible cible = traitement.cible();
        if (!portee.autorise(PermissionPilotage.TRAITER_ANOMALIES.code(), cible.site().toString())) {
            throw new AnomalieIntrouvable();
        }
        boolean estLisible = calcul.anomalies(commande.locataire(), Optional.of(cible.site()),
                AnomaliesValidation.plusAncien(horodatage.horloge().aujourdhui())).anomalies().stream()
                .anyMatch(vue -> vue.anomalie().cle().equals(cible.cle()));
        if (!estLisible) {
            throw new AnomalieIntrouvable();
        }
        traitements.ajouter(commande.locataire(), traitement);
    }

    private TraitementAnomalie traitement(TraiterAnomalieCommande commande) {
        TraiterAnomalieCommande.Traitement saisi = commande.traitement();
        ErreursValidation erreurs = new ErreursValidation();
        if (saisi.cle().filter(cle -> !cle.isBlank()).isEmpty()) {
            erreurs.ajouter("cle", CHAMP_REQUIS);
        }
        if (saisi.site().isEmpty()) {
            erreurs.ajouter("siteId", CHAMP_REQUIS);
        }
        Optional<EtatAnomalie> decision = erreurs.champ(() -> AnomaliesValidation.etat("decision", saisi.decision().orElse("")));
        erreurs.verifier();
        return new TraitementAnomalie(horodatage.identifiants().nouveau(), new TraitementAnomalie.Cible(saisi.cle().orElseThrow(),
                saisi.site().orElseThrow()), decision.orElseThrow(), saisi.motif(), commande.auteur(), horodatage.horloge().maintenant());
    }
}
