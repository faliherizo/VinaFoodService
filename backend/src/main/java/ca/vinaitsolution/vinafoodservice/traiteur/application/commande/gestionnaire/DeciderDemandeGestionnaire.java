package ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.DeciderDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.EnvironnementTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.EstimationCout;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.PorteeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.PreparationProposition;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Decision;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.PermissionTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TexteBorne;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Décision du chef (BPMN P7) sur une demande d'un site de sa portée d'examen (sinon 404) : accepter avec une proposition dont le
 * coût estimé est figé, refuser avec un motif, ou demander une précision ; toutes les erreurs par champ, puis la transition du
 * domaine (409 si l'état ne l'admet pas). L'écriture et l'avis au résident ({@code EtatDemandeTraiteurChange}) forment une seule
 * unité de travail (ADR 0171).
 */
public class DeciderDemandeGestionnaire {

    static final TexteBorne.Regle MESSAGE = new TexteBorne.Regle(2, 500, "message", "traiteur.decision.message-invalide");
    static final String MESSAGE_REQUIS = "traiteur.decision.message-requis";

    private final DemandeTraiteurRepository demandes;
    private final PorteeTraiteur portee;
    private final Services services;
    private final EnvironnementTraiteur environnement;

    /** Préparation de la proposition et estimation de son coût. */
    public record Services(PreparationProposition preparation, EstimationCout estimation) {

        public Services {
            Objects.requireNonNull(preparation, "preparation");
            Objects.requireNonNull(estimation, "estimation");
        }
    }

    public DeciderDemandeGestionnaire(DemandeTraiteurRepository demandes, PorteeTraiteur portee, Services services,
                                      EnvironnementTraiteur environnement) {
        this.demandes = demandes;
        this.portee = portee;
        this.services = services;
        this.environnement = environnement;
    }

    public void traiter(DeciderDemandeCommande commande) {
        DemandeTraiteur demande = demandes.charger(commande.locataire(), commande.demande())
                .filter(lue -> portee.autorise(PermissionTraiteur.EXAMINER, lue.identite().site()))
                .orElseThrow(DemandeIntrouvable::new);
        DeciderDemandeCommande.Saisie saisie = commande.saisie();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<Decision> decision = erreurs.champ(() -> Decision.lire(saisie.decision()));
        Optional<Optional<TexteBorne>> message = erreurs.champ(() -> TexteBorne.facultatif(saisie.message(), MESSAGE));
        if (decision.filter(Decision::exigeUnMessage).isPresent() && message.filter(Optional::isEmpty).isPresent()) {
            erreurs.ajouter("message", MESSAGE_REQUIS);
        }
        Optional<Proposition> proposition = decision.filter(lue -> lue == Decision.ACCEPTER)
                .flatMap(lue -> services.preparation().lire(commande.locataire(), saisie.proposition(), erreurs));
        erreurs.verifier();
        appliquer(demande, decision.orElseThrow(), new Motivation(message.orElseThrow(), proposition), commande);
        environnement.ecrireEtPublier(() -> demandes.enregistrer(demande), demande.changements());
    }

    /** Message au résident et proposition, validés. */
    private record Motivation(Optional<TexteBorne> message, Optional<Proposition> proposition) {
    }

    private void appliquer(DemandeTraiteur demande, Decision decision, Motivation motivation, DeciderDemandeCommande commande) {
        Instant maintenant = environnement.horloge().maintenant();
        if (decision == Decision.ACCEPTER) {
            Proposition proposition = motivation.proposition().orElseThrow();
            demande.accepter(new DemandeTraiteur.Acceptation(proposition, services.estimation().estimer(commande.locataire(),
                    demande.identite().site(), demande.besoin().moment().jour(), proposition)), commande.chef(), maintenant,
                    motivation.message());
            return;
        }
        TexteBorne message = motivation.message().orElseThrow();
        if (decision == Decision.REFUSER) {
            demande.refuser(message, commande.chef(), maintenant);
            return;
        }
        demande.demanderPrecision(message, commande.chef(), maintenant);
    }
}
