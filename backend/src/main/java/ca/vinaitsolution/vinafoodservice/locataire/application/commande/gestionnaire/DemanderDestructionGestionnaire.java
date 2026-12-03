package ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.DemanderDestructionCommande;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.DemandeDestruction;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Locataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.DestructionDejaDemandee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireNonSuspendu;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.DestructionRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.LocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.MotifDestruction;

/** Demande la destruction d'un tenant (MT-09 b, règle 1) : tenant suspendu, code confirmé, motif, une seule demande. */
public class DemanderDestructionGestionnaire {

    static final String CODE_INCORRECT = "locataire.code-confirmation-incorrect";

    private final LocataireRepository locataires;
    private final DestructionRepository destructions;
    private final Horloge horloge;

    public DemanderDestructionGestionnaire(LocataireRepository locataires, DestructionRepository destructions, Horloge horloge) {
        this.locataires = locataires;
        this.destructions = destructions;
        this.horloge = horloge;
    }

    public void traiter(DemanderDestructionCommande commande) {
        MotifDestruction motif = new MotifDestruction(commande.motif());
        Locataire locataire = locataires.charger(commande.locataire()).orElseThrow(LocataireIntrouvable::new);
        if (locataire.estActif()) {
            throw new LocataireNonSuspendu();
        }
        if (!locataire.profil().code().valeur().equals(commande.codeConfirmation())) {
            throw ValidationEchouee.surLeChamp("codeConfirmation", CODE_INCORRECT);
        }
        if (destructions.charger(commande.locataire()).isPresent()) {
            throw new DestructionDejaDemandee();
        }
        destructions.ajouter(DemandeDestruction.demander(new DemandeDestruction.Demande(commande.locataire(), commande.demandeur(), motif,
                horloge.maintenant())));
    }
}
