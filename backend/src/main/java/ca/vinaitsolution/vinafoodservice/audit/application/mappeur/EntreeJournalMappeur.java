package ca.vinaitsolution.vinafoodservice.audit.application.mappeur;

import ca.vinaitsolution.vinafoodservice.audit.application.vue.EntreeJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.domaine.entite.EntreeJournalConfiguration;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.DomaineConfiguration;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Entrée du domaine ⇄ vue lue (la vérification recalcule l'empreinte sur l'entrée reconstituée). */
public final class EntreeJournalMappeur {

    private EntreeJournalMappeur() {
    }

    public static EntreeJournalVue vue(EntreeJournalConfiguration entree) {
        Modification modification = entree.modification();
        return new EntreeJournalVue(entree.rang(), entree.horodatage(), modification.acteur(), modification.domaine().code(),
                modification.objet(), entree.version(), modification.contenu(),
                new EntreeJournalVue.Chainage(entree.chainage().precedente(), entree.chainage().empreinte()));
    }

    public static EntreeJournalConfiguration entree(LocataireId locataire, EntreeJournalVue vue) {
        return new EntreeJournalConfiguration(locataire, vue.rang(), vue.horodatage(), new Modification(vue.acteur(),
                new DomaineConfiguration(vue.domaine()), vue.objet(), vue.contenu()), vue.version(),
                new EntreeJournalConfiguration.Chainage(vue.chainage().precedente(), vue.chainage().empreinte()));
    }
}
