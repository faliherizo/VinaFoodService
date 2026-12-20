package ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.ModifierProfilCompositionCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.service.AdmissionProfils;
import ca.vinaitsolution.vinafoodservice.configuration.application.validator.ProfilCompositionValidation;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ProfilComposition;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.ProfilCompositionIntrouvable;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ProfilsCompositionRepository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Remplace un profil du tableau de bord (VF-52, ADR 0180) sur la version lue (ADR 0040) : mêmes règles qu'à la création, un rôle
 * du profil lui-même restant admis. Consigné au journal de configuration ; rend la nouvelle version.
 */
public class ModifierProfilCompositionGestionnaire {

    private final ProfilsCompositionRepository profils;
    private final AdmissionProfils admission;
    private final Horloge horloge;

    public ModifierProfilCompositionGestionnaire(ProfilsCompositionRepository profils, AdmissionProfils admission, Horloge horloge) {
        this.profils = Objects.requireNonNull(profils, "profils");
        this.admission = Objects.requireNonNull(admission, "admission");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /**
     * @throws ProfilCompositionIntrouvable profil inconnu ou d'un autre tenant (404)
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente version lue dépassée (409)
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee par champ
     */
    @ModificationConfiguration(domaine = "configuration.tableau-de-bord-profil.modifier", objet = "profil")
    public VersionAgregat traiter(ModifierProfilCompositionCommande commande) {
        List<ProfilComposition> existants = profils.tous(commande.locataire());
        ProfilComposition courant = existants.stream().filter(profil -> profil.id().equals(commande.profil())).findFirst()
                .orElseThrow(ProfilCompositionIntrouvable::new);
        ProfilComposition modifie = courant.modifier(ProfilCompositionValidation.contenu(commande.contenu(),
                        admission.admis(commande.locataire(), existants, Optional.of(courant.id()))),
                new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        profils.remplacer(modifie);
        return modifie.revision().version();
    }
}
