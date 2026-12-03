package ca.vinaitsolution.vinafoodservice.locataire.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.ApprobationParLeDemandeur;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.DestructionDejaExecutee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Attestation;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Effacement;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.MotifDestruction;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Demande de destruction d'un tenant (MT-09 b, règles 2 et 4) : approuvée par une autre personne que le demandeur, une seule fois ;
 * l'attestation porte l'empreinte du contenu canonique.
 */
public final class DemandeDestruction {

    private final Demande demande;
    private Optional<Attestation> attestation;

    /** Tenant, demandeur, motif et moment de la demande. */
    public record Demande(LocataireId locataire, Acteur demandeur, MotifDestruction motif, Instant demandeeLe) {

        public Demande {
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(demandeur, "demandeur");
            Objects.requireNonNull(motif, "motif");
            Objects.requireNonNull(demandeeLe, "demandeeLe");
        }
    }

    public DemandeDestruction(Demande demande, Optional<Attestation> attestation) {
        this.demande = Objects.requireNonNull(demande, "demande");
        this.attestation = Objects.requireNonNull(attestation, "attestation");
    }

    public static DemandeDestruction demander(Demande demande) {
        return new DemandeDestruction(demande, Optional.empty());
    }

    /** Vérifie qu'un approbateur peut exécuter la destruction (règle 2), avant tout effacement. */
    public void verifierApprobation(Acteur approbateur) {
        if (attestation.isPresent()) {
            throw new DestructionDejaExecutee();
        }
        if (approbateur.equals(demande.demandeur())) {
            throw new ApprobationParLeDemandeur();
        }
    }

    /** Contenu canonique attesté : une ligne par élément, tables en ordre alphabétique. */
    public String contenuCanonique(Effacement effacement) {
        String tables = effacement.decompte().entrySet().stream().map(entree -> entree.getKey() + "=" + entree.getValue())
                .collect(Collectors.joining("\n"));
        return String.join("\n", "tenant=" + demande.locataire().valeur(), "demandeur=" + demande.demandeur().sujet(),
                "motif=" + demande.motif().texte(), "demandeeLe=" + demande.demandeeLe(), "approbateur=" + effacement.approbateur().sujet(),
                "executeeLe=" + effacement.executeeLe(), "sauvegardesExpirentLe=" + effacement.sauvegardesExpirentLe(), tables);
    }

    public void attester(Attestation attestee) {
        verifierApprobation(attestee.effacement().approbateur());
        attestation = Optional.of(attestee);
    }

    public Demande demande() {
        return demande;
    }

    public Optional<Attestation> attestation() {
        return attestation;
    }
}
