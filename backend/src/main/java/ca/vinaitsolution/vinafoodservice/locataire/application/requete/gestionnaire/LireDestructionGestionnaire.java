package ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.locataire.application.requete.LireDestructionRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.DestructionVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.DemandeDestruction;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.DestructionRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Attestation;

import java.util.Optional;

/** Demande de destruction d'un tenant et son attestation (MT-09 b, CA-4). */
public class LireDestructionGestionnaire {

    private final DestructionRepository destructions;

    public LireDestructionGestionnaire(DestructionRepository destructions) {
        this.destructions = destructions;
    }

    public Optional<DestructionVue> traiter(LireDestructionRequete requete) {
        return destructions.charger(requete.locataire()).map(LireDestructionGestionnaire::vue);
    }

    private static DestructionVue vue(DemandeDestruction destruction) {
        DemandeDestruction.Demande demande = destruction.demande();
        return new DestructionVue(demande.demandeur().sujet(), demande.motif().texte(), demande.demandeeLe(),
                destruction.attestation().map(LireDestructionGestionnaire::attestation));
    }

    private static DestructionVue.AttestationVue attestation(Attestation attestation) {
        return new DestructionVue.AttestationVue(attestation.effacement().approbateur().sujet(), attestation.effacement().executeeLe(),
                attestation.effacement().decompte(), attestation.effacement().total(), attestation.effacement().sauvegardesExpirentLe(),
                attestation.empreinte());
    }
}
