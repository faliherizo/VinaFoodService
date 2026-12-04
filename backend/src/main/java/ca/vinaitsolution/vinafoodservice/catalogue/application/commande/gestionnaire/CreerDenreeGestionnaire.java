package ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.CreerDenreeCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ReferencesCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.CatalogueHorsPortee;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CategorieId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CodeDenree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.NomDenree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PermissionCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Inscrit une denrée au catalogue du tenant (EF-29) : code produit unique, nom, catégorie et unité principale en vigueur dans les
 * catalogues que le tenant a désignés. Toutes les erreurs de champ sont rendues ensemble.
 */
public class CreerDenreeGestionnaire extends EditionDenreeGestionnaire {

    static final String CATEGORIE_INCONNUE = "catalogue.denree.categorie-inconnue";
    static final String UNITE_INCONNUE = "catalogue.denree.unite-inconnue";

    private final GenerateurIdentifiant generateur;

    public CreerDenreeGestionnaire(Services services, GenerateurIdentifiant generateur) {
        super(services);
        this.generateur = generateur;
    }

    @ModificationConfiguration(domaine = "catalogue.denree.creer")
    public DenreeId traiter(CreerDenreeCommande commande) {
        if (!services().portee().estOuverte(PermissionCatalogue.ECRIRE)) {
            throw new CatalogueHorsPortee();
        }
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeDenree> code = erreurs.champ(() -> new CodeDenree(commande.code()));
        Optional<NomDenree> nom = erreurs.champ(() -> new NomDenree(commande.nom()));
        Optional<UUID> categorie = enVigueur(commande, commande.categorieId(), ReferencesCatalogue.Usage.CATEGORIES);
        if (categorie.isEmpty()) {
            erreurs.ajouter("categorieId", CATEGORIE_INCONNUE);
        }
        Optional<UUID> unite = enVigueur(commande, commande.unitePrincipaleId(), ReferencesCatalogue.Usage.UNITES);
        if (unite.isEmpty()) {
            erreurs.ajouter("unitePrincipaleId", UNITE_INCONNUE);
        }
        erreurs.verifier();
        Denree denree = Denree.nouvelle(new Denree.Identite(new DenreeId(generateur.nouveau()), commande.locataire(),
                        new UniteId(unite.orElseThrow())),
                new Denree.Fiche(code.orElseThrow(), nom.orElseThrow(), new CategorieId(categorie.orElseThrow()), Map.of()),
                Revision.initiale(commande.auteur(), services().horloge().maintenant()));
        services().denrees().ajouter(denree);
        return denree.id();
    }

    private Optional<UUID> enVigueur(CreerDenreeCommande commande, Optional<UUID> saisi, ReferencesCatalogue.Usage usage) {
        return saisi.filter(id -> services().references().enVigueur(commande.locataire(), usage).contains(id));
    }
}
