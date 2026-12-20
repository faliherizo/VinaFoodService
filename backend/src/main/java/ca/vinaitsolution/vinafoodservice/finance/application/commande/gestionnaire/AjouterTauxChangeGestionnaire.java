package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.AjouterTauxChangeCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.service.DeviseTenue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TauxChangeCreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TauxChange;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TauxChangeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceTaux;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxChangeId;

/**
 * Ajoute un taux de change saisi au référentiel du tenant (VF-44, EF-51 ; ADR 0172) : vers la devise de tenue, en ajout seul ; le
 * dernier ajouté fait foi pour la même devise et la même date d'effet. L'ajout est consigné au journal de configuration.
 */
public class AjouterTauxChangeGestionnaire {

    private final TauxChangeRepository taux;
    private final DeviseTenue tenue;
    private final Horloge horloge;
    private final GenerateurIdentifiant identifiants;

    public AjouterTauxChangeGestionnaire(TauxChangeRepository taux, DeviseTenue tenue, Horloge horloge, GenerateurIdentifiant identifiants) {
        this.taux = taux;
        this.tenue = tenue;
        this.horloge = horloge;
        this.identifiants = identifiants;
    }

    @ModificationConfiguration(domaine = "finance.taux-change.ajouter")
    public TauxChangeCreeVue traiter(AjouterTauxChangeCommande commande) {
        TauxChange ajoute = TauxChange.ajouter(new TauxChangeId(identifiants.nouveau()), commande.locataire(),
                new TauxChange.Saisie(commande.devise(), commande.dateEffet(), commande.taux()),
                new TauxChange.Contexte(tenue.de(commande.locataire()), SourceTaux.SAISIE, new Acte(commande.auteur(), horloge.maintenant())));
        taux.ajouter(ajoute);
        return new TauxChangeCreeVue(ajoute.id().valeur());
    }
}
