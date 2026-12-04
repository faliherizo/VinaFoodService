package ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.CreerRegionCommande;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Region;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.RegionRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CodeStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.RegionId;

import java.util.Optional;

/** Crée une région du tenant (VF-01a, CA-1) ; l'unicité du code est garantie par la base. */
public class CreerRegionGestionnaire {

    private final RegionRepository regions;
    private final GenerateurIdentifiant generateur;

    public CreerRegionGestionnaire(RegionRepository regions, GenerateurIdentifiant generateur) {
        this.regions = regions;
        this.generateur = generateur;
    }

    @ModificationConfiguration(domaine = "organisation.region.creer")
    public RegionId traiter(CreerRegionCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeStructure> code = erreurs.champ(() -> new CodeStructure(commande.code()));
        Optional<NomStructure> nom = erreurs.champ(() -> new NomStructure(commande.nom()));
        erreurs.verifier();
        Region region = new Region(new RegionId(generateur.nouveau()), commande.locataire(),
                new Description(code.orElseThrow(), nom.orElseThrow()));
        regions.ajouter(region);
        return region.id();
    }
}
