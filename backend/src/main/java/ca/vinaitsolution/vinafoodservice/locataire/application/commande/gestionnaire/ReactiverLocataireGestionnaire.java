package ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ReactiverLocataireCommande;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Locataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.DemandeDestruction;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireDetruit;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.DestructionRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.LocataireRepository;

/** Réactive un tenant suspendu (MT-01, CA-3) : effet à la requête suivante. */
public class ReactiverLocataireGestionnaire {

    private final LocataireRepository locataires;
    private final DestructionRepository destructions;

    public ReactiverLocataireGestionnaire(LocataireRepository locataires, DestructionRepository destructions) {
        this.locataires = locataires;
        this.destructions = destructions;
    }

    /** Un tenant dont les données sont détruites ne se réactive pas (MT-09 b, règle 5). */
    public void traiter(ReactiverLocataireCommande commande) {
        if (destructions.charger(commande.locataire()).flatMap(DemandeDestruction::attestation).isPresent()) {
            throw new LocataireDetruit();
        }
        Locataire locataire = locataires.charger(commande.locataire()).orElseThrow(LocataireIntrouvable::new);
        locataire.reactiver();
        locataires.mettreAJour(locataire);
    }
}
