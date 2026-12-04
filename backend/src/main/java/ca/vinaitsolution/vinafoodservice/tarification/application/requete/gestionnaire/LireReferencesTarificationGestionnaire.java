package ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ReferencesTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireReferencesTarificationRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.service.VisibiliteTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ReferenceVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ReferencesTarificationVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PerimetreTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Fournisseurs et sites proposés aux écrans de la tarification, réduits au périmètre de l'utilisateur (ADR 0139) : le sien pour un
 * fournisseur (aucun site), ceux de ses contrats et ses sites pour un chef de site.
 */
public class LireReferencesTarificationGestionnaire {

    private final ReferencesTarification references;
    private final PorteeTarification portee;
    private final VisibiliteTarification visibilite;

    public LireReferencesTarificationGestionnaire(ReferencesTarification references, PorteeTarification portee,
                                                  VisibiliteTarification visibilite) {
        this.references = references;
        this.portee = portee;
        this.visibilite = visibilite;
    }

    @ReferentielBorne
    public ReferencesTarificationVue traiter(LireReferencesTarificationRequete requete) {
        PerimetreTarification perimetre = portee.perimetre(PermissionTarification.LIRE);
        Optional<Set<FournisseurId>> fournisseurs = visibilite.fournisseurs(requete.locataire(), perimetre);
        List<ReferenceVue> visibles = references.fournisseurs(requete.locataire()).stream()
                .filter(fournisseur -> VisibiliteTarification.voit(fournisseurs, new FournisseurId(fournisseur.id()))).toList();
        return new ReferencesTarificationVue(visibles, sites(requete, perimetre), perimetre.nature().name());
    }

    private List<ReferenceVue> sites(LireReferencesTarificationRequete requete, PerimetreTarification perimetre) {
        return switch (perimetre) {
            case PerimetreTarification.ToutLeTenant tout -> references.sites(requete.locataire());
            case PerimetreTarification.DuFournisseur fournisseur -> List.of();
            case PerimetreTarification.DesSites desSites -> references.sites(requete.locataire()).stream()
                    .filter(site -> desSites.sites().contains(new SiteId(site.id()))).toList();
        };
    }
}
