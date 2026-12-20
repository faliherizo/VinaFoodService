package ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.CreerProfilCompositionCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.service.AdmissionProfils;
import ca.vinaitsolution.vinafoodservice.configuration.application.validator.ProfilCompositionValidation;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ProfilComposition;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ProfilsCompositionRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ProfilCompositionId;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Crée un profil du tableau de bord du tenant (VF-52, EF-60, ADR 0180) : nom, priorité, rôles du tenant libres de tout autre profil
 * et indicateurs ; au plus {@value ProfilComposition#MAXIMUM} profils. Consigné au journal de configuration.
 */
public class CreerProfilCompositionGestionnaire {

    public static final String TROP_DE_PROFILS = "configuration.tableau.profils-trop-nombreux";

    /** Services techniques injectés : identifiants et horloge. */
    public record Services(GenerateurIdentifiant generateur, Horloge horloge) {

        public Services {
            Objects.requireNonNull(generateur, "generateur");
            Objects.requireNonNull(horloge, "horloge");
        }
    }

    private final ProfilsCompositionRepository profils;
    private final AdmissionProfils admission;
    private final Services services;

    public CreerProfilCompositionGestionnaire(ProfilsCompositionRepository profils, AdmissionProfils admission, Services services) {
        this.profils = Objects.requireNonNull(profils, "profils");
        this.admission = Objects.requireNonNull(admission, "admission");
        this.services = Objects.requireNonNull(services, "services");
    }

    /**
     * @throws RegleMetierViolee au-delà du nombre de profils permis (422)
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee par champ
     */
    @ModificationConfiguration(domaine = "configuration.tableau-de-bord-profil.creer")
    public ProfilCompositionId traiter(CreerProfilCompositionCommande commande) {
        List<ProfilComposition> existants = profils.tous(commande.locataire());
        if (existants.size() >= ProfilComposition.MAXIMUM) {
            throw new RegleMetierViolee(TROP_DE_PROFILS);
        }
        ProfilCompositionId id = new ProfilCompositionId(services.generateur().nouveau());
        profils.ajouter(new ProfilComposition(commande.locataire(), id, ProfilCompositionValidation.contenu(commande.contenu(),
                admission.admis(commande.locataire(), existants, Optional.empty())),
                Revision.initiale(commande.auteur(), services.horloge().maintenant())));
        return id;
    }
}
