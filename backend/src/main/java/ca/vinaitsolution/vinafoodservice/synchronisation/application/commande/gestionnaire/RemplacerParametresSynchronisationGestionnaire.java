package ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.RemplacerParametresSynchronisationCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.ParametresSynchronisationVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.entite.ParametresSynchronisation;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.ParametresSynchronisationRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;

/**
 * Remplace la durée de vie hors ligne du tenant sur la version lue (VF-40, ADR 0040) : la durée est validée par champ, puis écrite
 * sous condition de version ; le remplacement est consigné au journal de configuration. La nouvelle durée vaut pour les données
 * téléchargées ensuite et pour la fenêtre d'admission des saisies rejouées.
 */
public class RemplacerParametresSynchronisationGestionnaire {

    private final ParametresSynchronisationRepository parametres;
    private final Horloge horloge;

    public RemplacerParametresSynchronisationGestionnaire(ParametresSynchronisationRepository parametres, Horloge horloge) {
        this.parametres = parametres;
        this.horloge = horloge;
    }

    /**
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee     durée absente ou hors bornes
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente version dépassée
     */
    @ModificationConfiguration(domaine = "synchronisation.parametres.remplacer")
    public ParametresSynchronisationVue traiter(RemplacerParametresSynchronisationCommande commande) {
        DureeHorsLigne duree = DureeHorsLigne.saisie(commande.dureeHorsLigneHeures());
        ParametresSynchronisation courants = parametres.charger(commande.locataire())
                .orElseGet(() -> ParametresSynchronisation.parDefaut(commande.locataire()));
        courants.remplacer(duree, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(courants, commande.versionLue());
        return new ParametresSynchronisationVue(duree.heures(), courants.revision().version().numero());
    }
}
