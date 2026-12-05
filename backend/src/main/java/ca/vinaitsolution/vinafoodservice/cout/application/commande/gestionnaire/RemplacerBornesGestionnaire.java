package ca.vinaitsolution.vinafoodservice.cout.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.cout.application.commande.RemplacerBornesCommande;
import ca.vinaitsolution.vinafoodservice.cout.application.validator.BornesValidation;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.entite.BornesIntervalle;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.BornesHorsPortee;
import ca.vinaitsolution.vinafoodservice.cout.domaine.port.BornesIntervalleRepository;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Bornes;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.PermissionCout;

/**
 * Remplace les bornes d'intervalle d'un type de plat sur la version lue (VF-06, CA-8 ; ADR 0040) ; le remplacement est consigné au
 * journal de configuration. Les bornes valent pour tous les sites : il faut écrire sur tout le tenant.
 */
public class RemplacerBornesGestionnaire {

    private final BornesIntervalleRepository bornes;
    private final BornesValidation validation;
    private final PorteeUtilisateur portee;
    private final Horloge horloge;

    public RemplacerBornesGestionnaire(BornesIntervalleRepository bornes, BornesValidation validation, PorteeUtilisateur portee,
                                       Horloge horloge) {
        this.bornes = bornes;
        this.validation = validation;
        this.portee = portee;
        this.horloge = horloge;
    }

    /**
     * @throws BornesHorsPortee   si {@code cout.ecrire} ne vaut pas sur tout le tenant
     * @throws ValidationEchouee  sur {@code typePlatId}, {@code borneBasse} et {@code borneHaute}, toutes les erreurs à la fois
     */
    @ModificationConfiguration(domaine = "cout.bornes.remplacer", objet = "typePlat")
    public VersionEnregistreeVue traiter(RemplacerBornesCommande commande) {
        if (portee.installationsAutorisees(PermissionCout.ECRIRE.code()).isPresent()) {
            throw new BornesHorsPortee();
        }
        Bornes saisies = validation.valider(commande.locataire(), commande.typePlat(), commande.saisie());
        Modification modification = new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant());
        BornesIntervalle remplacees = bornes.charger(commande.locataire(), commande.typePlat())
                .map(courantes -> courantes.remplacer(saisies, modification))
                .orElseGet(() -> BornesIntervalle.definir(commande.locataire(), commande.typePlat(), saisies, modification));
        bornes.enregistrer(remplacees, commande.versionLue());
        return new VersionEnregistreeVue(remplacees.revision().version().numero());
    }
}
