package ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.OuvrirLieuStockageCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.TypesStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.LieuStockage;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.LieuStockageRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CodeStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PermissionOrganisation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeLieuId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;

import java.util.Optional;

/** Ouvre un lieu de stockage dans un site ouvert du tenant (VF-01a, CA-3) ; son type est une valeur en vigueur du catalogue désigné. */
public class OuvrirLieuStockageGestionnaire {

    static final String TYPE_INCONNU = "organisation.lieu-stockage.type-inconnu";

    private final Depots depots;
    private final GenerateurIdentifiant generateur;
    private final PorteeUtilisateur portee;
    private final TypesStructure types;

    /** Agrégats écrits ou consultés. */
    public record Depots(InstallationRepository installations, LieuStockageRepository lieux) {
    }

    public OuvrirLieuStockageGestionnaire(Depots depots, GenerateurIdentifiant generateur, PorteeUtilisateur portee,
                                          TypesStructure types) {
        this.depots = depots;
        this.generateur = generateur;
        this.portee = portee;
        this.types = types;
    }

    @ModificationConfiguration(domaine = "organisation.lieu-stockage.ouvrir")
    public LieuStockageId traiter(OuvrirLieuStockageCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeStructure> code = erreurs.champ(() -> new CodeStructure(commande.code()));
        Optional<NomStructure> nom = erreurs.champ(() -> new NomStructure(commande.nom()));
        commande.type().filter(type -> !estEnVigueur(commande, type))
                .ifPresent(type -> erreurs.ajouter("typeId", TYPE_INCONNU));
        erreurs.verifier();
        Installation installation = depots.installations().charger(commande.locataire(), commande.installation())
                .filter(trouvee -> portee.autorise(PermissionOrganisation.ADMINISTRER.code(), trouvee.id().valeur().toString()))
                .orElseThrow(InstallationIntrouvable::new);
        LieuStockage lieu = installation.ouvrirLieuStockage(new LieuStockageId(generateur.nouveau()),
                new Description(code.orElseThrow(), nom.orElseThrow()), commande.type());
        depots.lieux().ajouter(lieu);
        return lieu.id();
    }

    private boolean estEnVigueur(OuvrirLieuStockageCommande commande, TypeLieuId type) {
        return types.types(commande.locataire(), UsageCatalogue.TYPES_LIEU).stream()
                .anyMatch(connu -> connu.estEnVigueur() && connu.id().equals(type.valeur()));
    }
}
