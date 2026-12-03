package ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.CloreEvenementCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.RapportVue;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.EvenementSecurite;
import ca.vinaitsolution.vinafoodservice.incident.domaine.exception.EvenementIntrouvable;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.EvenementSecuriteRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.EvenementSecuriteId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RapportPostEvenement;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.TexteRubrique;

import java.util.ArrayList;
import java.util.List;

/** Clôt un événement par son rapport post-événement (ST-12 a, règle 4, CA-4) : trois parties obligatoires, refus par champ. */
public class CloreEvenementGestionnaire {

    static final String PARTIE_REQUISE = "incident.rapport-requis";

    private final EvenementSecuriteRepository evenements;
    private final Horloge horloge;

    public CloreEvenementGestionnaire(EvenementSecuriteRepository evenements, Horloge horloge) {
        this.evenements = evenements;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "incident.evenement.clore", objet = "evenement")
    public void traiter(CloreEvenementCommande commande) {
        RapportVue rapport = commande.rapport();
        List<ErreurChamp> erreurs = new ArrayList<>();
        controler("causes", rapport.causes(), erreurs);
        controler("actions", rapport.actions(), erreurs);
        controler("mesuresPreventives", rapport.mesuresPreventives(), erreurs);
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        EvenementSecurite evenement = evenements.charger(commande.locataire(), new EvenementSecuriteId(commande.evenement()))
                .orElseThrow(EvenementIntrouvable::new);
        evenement.clore(new EvenementSecurite.Cloture(new RapportPostEvenement(rapport.causes().strip(), rapport.actions().strip(),
                rapport.mesuresPreventives().strip()), horloge.maintenant()));
        evenements.mettreAJour(evenement);
    }

    private static void controler(String champ, String valeur, List<ErreurChamp> erreurs) {
        if (!TexteRubrique.estValide(valeur)) {
            erreurs.add(new ErreurChamp(champ, PARTIE_REQUISE));
        }
    }
}
