package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.DemandeDestruction;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Attestation;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Effacement;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.MotifDestruction;

import java.time.Instant;
import java.util.Map;

/** Demandes et attestations de destruction d'exemple. */
public final class DestructionFabrique {

    public static final Instant MAINTENANT = Instant.parse("2026-11-12T20:00:00Z");
    public static final Acteur DEMANDEUR = new Acteur("operateur-a");
    public static final Acteur APPROBATEUR = new Acteur("operateur-b");
    public static final String EMPREINTE = "a".repeat(64);

    private DestructionFabrique() {
    }

    public static DemandeDestruction demandee(LocataireId locataire) {
        return DemandeDestruction.demander(new DemandeDestruction.Demande(locataire, DEMANDEUR, new MotifDestruction("Fin du contrat signé"),
                MAINTENANT));
    }

    public static Attestation attestation() {
        return new Attestation(new Effacement(APPROBATEUR, MAINTENANT, Map.of("patient.patient", 3L, "alerte.alerte", 2L),
                MAINTENANT.plusSeconds(86_400L * 35)), EMPREINTE);
    }
}
