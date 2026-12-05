package ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ApprouverDestructionCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.EffacementTenant;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.EmpreinteAttestation;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.TransactionPlateforme;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.DemandeDestruction;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.evenement.LocataireEfface;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.DestructionIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.DestructionRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Attestation;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Effacement;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/**
 * Approuve et exécute la destruction (MT-09 b, règles 2 à 4) : une autre personne que le demandeur ; effacement et attestation
 * dans une même transaction ; expiration des sauvegardes déclarée selon leur rétention.
 */
public class ApprouverDestructionGestionnaire {

    private final DestructionRepository destructions;
    private final EffacementTenant effacement;
    private final Services services;

    /**
     * Transaction, horloge, empreinte, rétention déclarée des sauvegardes et publication de {@link LocataireEfface} (les modules
     * retirent alors ce qu'ils gardent hors de la base).
     */
    public record Services(TransactionPlateforme transaction, Horloge horloge, EmpreinteAttestation empreinte, Duration retentionSauvegardes,
                           PublicateurEvenements publicateur) {
    }

    public ApprouverDestructionGestionnaire(DestructionRepository destructions, EffacementTenant effacement, Services services) {
        this.destructions = destructions;
        this.effacement = effacement;
        this.services = services;
    }

    public Attestation traiter(ApprouverDestructionCommande commande) {
        return services.transaction().executer(() -> {
            DemandeDestruction demande = destructions.charger(commande.locataire()).orElseThrow(DestructionIntrouvable::new);
            demande.verifierApprobation(commande.approbateur());
            Map<String, Long> decompte = effacement.effacer(commande.locataire());
            services.publicateur().publier(new LocataireEfface(commande.locataire()));
            Instant maintenant = services.horloge().maintenant();
            Effacement effectue = new Effacement(commande.approbateur(), maintenant, decompte, maintenant.plus(services.retentionSauvegardes()));
            Attestation attestation = new Attestation(effectue, services.empreinte().sha256(demande.contenuCanonique(effectue)));
            demande.attester(attestation);
            destructions.attester(demande);
            return attestation;
        });
    }
}
