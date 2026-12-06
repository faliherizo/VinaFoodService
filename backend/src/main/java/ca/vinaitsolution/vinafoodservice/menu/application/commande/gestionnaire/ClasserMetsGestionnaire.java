package ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.ClasserMetsCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ClassementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ParametrageHorsPortee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.MetsIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ClassementMetsRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamillesDuMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Remplace les familles d'aliments d'un mets sur la version lue (VF-08, CA-3 ; ADR 0119) ; consigné au journal de configuration. Le
 * classement vaut pour tous les sites : il faut configurer sur tout le tenant.
 */
public class ClasserMetsGestionnaire {

    public static final String FAMILLE_INCONNUE = "menu.mets.famille-inconnue";
    public static final String FAMILLE_EN_DOUBLE = "menu.mets.famille-en-double";

    private final ClassementMetsRepository classements;
    private final MetsMenu mets;
    private final ReferencesMenu references;
    private final Services services;

    /** Services techniques injectés. */
    public record Services(PorteeUtilisateur portee, Horloge horloge) {
    }

    public ClasserMetsGestionnaire(ClassementMetsRepository classements, MetsMenu mets, ReferencesMenu references, Services services) {
        this.classements = classements;
        this.mets = mets;
        this.references = references;
        this.services = services;
    }

    /**
     * @throws ParametrageHorsPortee si {@code menu.configurer} ne vaut pas sur tout le tenant
     * @throws MetsIntrouvable         pour un mets sans version active ou d'un autre tenant
     */
    @ModificationConfiguration(domaine = "menu.mets.classer", objet = "recette")
    public VersionEnregistreeVue traiter(ClasserMetsCommande commande) {
        if (services.portee().installationsAutorisees(PermissionMenu.CONFIGURER.code()).isPresent()) {
            throw new ParametrageHorsPortee();
        }
        if (mets.actifs(commande.locataire(), Set.of(commande.recette())).isEmpty()) {
            throw new MetsIntrouvable();
        }
        FamillesDuMets familles = valider(commande);
        ClassementMets classement = classements.charger(commande.locataire(), commande.recette())
                .orElseGet(() -> ClassementMets.jamaisClasse(commande.locataire(), commande.recette()))
                .remplacer(familles, new Modification(commande.versionLue(), commande.auteur(), services.horloge().maintenant()));
        classements.enregistrer(classement, commande.versionLue());
        return new VersionEnregistreeVue(classement.revision().version().numero());
    }

    /** Familles distinctes (CA-3 : un doublon est refusé, jamais fusionné), connues et en vigueur ; erreurs sur {@code familles}. */
    private FamillesDuMets valider(ClasserMetsCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        List<UUID> saisies = commande.familles();
        if (saisies.contains(null)
                || !references.enVigueur(commande.locataire(), ReferencesMenu.Usage.FAMILLES).containsAll(saisies)) {
            erreurs.ajouter("familles", FAMILLE_INCONNUE);
        }
        if (saisies.stream().distinct().count() < saisies.size()) {
            erreurs.ajouter("familles", FAMILLE_EN_DOUBLE);
        }
        Optional<FamillesDuMets> familles = erreurs.champ(() -> new FamillesDuMets(
                saisies.stream().filter(Objects::nonNull).map(FamilleId::new).collect(Collectors.toSet())));
        erreurs.verifier();
        return familles.orElseThrow();
    }
}
