package ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ValiderPrefactureCommande;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Prefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.PrefactureIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.PrefactureRepository;

/** Valide une préfacture, qui devient immuable et exportable (MT-10 c, règle 4). */
public class ValiderPrefactureGestionnaire {

    private final PrefactureRepository prefactures;
    private final Horloge horloge;

    public ValiderPrefactureGestionnaire(PrefactureRepository prefactures, Horloge horloge) {
        this.prefactures = prefactures;
        this.horloge = horloge;
    }

    public void traiter(ValiderPrefactureCommande commande) {
        Prefacture prefacture = prefactures.charger(commande.prefacture()).orElseThrow(PrefactureIntrouvable::new);
        prefacture.valider(commande.acteur().sujet(), horloge.maintenant());
        prefactures.enregistrer(prefacture);
    }
}
