package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.DemandeDestruction;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.DestructionRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Demandes de destruction en mémoire, même contrat que l'adaptateur JPA (copies : une modification non enregistrée ne se voit pas). */
public final class DestructionMemoire implements DestructionRepository {

    private final Map<LocataireId, DemandeDestruction> demandes = new HashMap<>();

    @Override
    public Optional<DemandeDestruction> charger(LocataireId locataire) {
        return Optional.ofNullable(demandes.get(locataire)).map(DestructionMemoire::copie);
    }

    @Override
    public void ajouter(DemandeDestruction demande) {
        demandes.put(demande.demande().locataire(), copie(demande));
    }

    @Override
    public void attester(DemandeDestruction demande) {
        demandes.put(demande.demande().locataire(), copie(demande));
    }

    private static DemandeDestruction copie(DemandeDestruction demande) {
        return new DemandeDestruction(demande.demande(), demande.attestation());
    }
}
