package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.DefinirCorrespondanceComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.mappeur.EchangesComptablesMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.port.FournisseursConnectables;
import ca.vinaitsolution.vinafoodservice.integration.application.port.SitesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.ObjetInterneInconnu;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeExterne;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Correspondance;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;

import java.util.Optional;
import java.util.UUID;

/**
 * Définit la correspondance d'un code comptable (VF-27) : fonction administrative sur tout le tenant. Un centre de coûts désigne un site
 * du tenant, un fournisseur une organisation partenaire fournisseur (422 sinon) ; un article désigne une denrée, contrôlée par la finance
 * à l'import (la denrée doit figurer sur la commande facturée). Un objet n'a qu'un code par nature (409). Consigné au journal de
 * configuration.
 */
public class DefinirCorrespondanceComptableGestionnaire {

    static final String INTERNE_REQUIS = "integration.comptable.interne-requis";

    private final CorrespondanceRepository correspondances;
    private final Objets objets;
    private final PorteeEchanges portee;

    /** Sites et fournisseurs du tenant. */
    public record Objets(SitesComptables sites, FournisseursConnectables fournisseurs) {
    }

    public DefinirCorrespondanceComptableGestionnaire(CorrespondanceRepository correspondances, Objets objets, PorteeEchanges portee) {
        this.correspondances = correspondances;
        this.objets = objets;
        this.portee = portee;
    }

    @ModificationConfiguration(domaine = "integration.correspondance.definir", objet = "code")
    public void traiter(DefinirCorrespondanceComptableCommande commande) {
        portee.exigerToutLeTenant(PermissionIntegration.CONNECTER);
        ErreursValidation erreurs = new ErreursValidation();
        Optional<TypeCorrespondance> type = erreurs.champ(() -> EchangesComptablesMappeur.typeCorrespondance(commande.type()));
        Optional<CodeExterne> code = erreurs.champ(() -> new CodeExterne(commande.code()));
        if (commande.interne().isEmpty()) {
            erreurs.ajouter("interne", INTERNE_REQUIS);
        }
        erreurs.verifier();
        UUID interne = commande.interne().orElseThrow();
        if (!existe(commande, type.orElseThrow(), interne)) {
            throw new ObjetInterneInconnu();
        }
        correspondances.definir(commande.locataire(), new Correspondance(type.orElseThrow(), code.orElseThrow(), interne));
    }

    private boolean existe(DefinirCorrespondanceComptableCommande commande, TypeCorrespondance type, UUID interne) {
        return switch (type) {
            case CENTRE_COUTS -> objets.sites().sites(commande.locataire()).stream().anyMatch(site -> site.id().equals(interne));
            case FOURNISSEUR -> objets.fournisseurs().fournisseur(commande.locataire(), new FournisseurId(interne)).isPresent();
            case ARTICLE -> true;
        };
    }
}
