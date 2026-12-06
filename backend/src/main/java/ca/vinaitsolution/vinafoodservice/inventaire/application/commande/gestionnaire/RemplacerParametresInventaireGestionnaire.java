package ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.RemplacerParametresInventaireCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ParametresInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.ParametresHorsPortee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.ParametresInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;

import java.util.Optional;

/**
 * Remplace les paramètres de l'inventaire du tenant sur la version lue (VF-11, CA-11 ; ADR 0040), consigné au journal de
 * configuration. Ils valent pour tous les sites : il faut configurer sur tout le tenant.
 */
public class RemplacerParametresInventaireGestionnaire {

    public static final String COMPTAGE_REQUIS = "inventaire.parametres.comptage-requis";

    private final ParametresInventaireRepository parametres;
    private final PorteeUtilisateur portee;
    private final Horloge horloge;

    public RemplacerParametresInventaireGestionnaire(ParametresInventaireRepository parametres, PorteeUtilisateur portee, Horloge horloge) {
        this.parametres = parametres;
        this.portee = portee;
        this.horloge = horloge;
    }

    /**
     * @throws ParametresHorsPortee si {@code inventaire.configurer} ne vaut pas sur tout le tenant
     * @throws ValidationEchouee    sur {@code seuilEcart} et {@code comptageAveugle}
     */
    @ModificationConfiguration(domaine = "inventaire.parametres.remplacer")
    public VersionEnregistreeVue traiter(RemplacerParametresInventaireCommande commande) {
        if (portee.installationsAutorisees(PermissionInventaire.CONFIGURER.code()).isPresent()) {
            throw new ParametresHorsPortee();
        }
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SeuilEcart> seuil = erreurs.champ(() -> new SeuilEcart(commande.seuilEcart().orElse(0)));
        if (commande.comptageAveugle().isEmpty()) {
            erreurs.ajouter("comptageAveugle", COMPTAGE_REQUIS);
        }
        erreurs.verifier();
        ParametresInventaire nouveaux = parametres.charger(commande.locataire()).remplacer(seuil.orElseThrow(),
                commande.comptageAveugle().orElseThrow(), new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(nouveaux, commande.versionLue());
        return new VersionEnregistreeVue(nouveaux.revision().version().numero());
    }
}
