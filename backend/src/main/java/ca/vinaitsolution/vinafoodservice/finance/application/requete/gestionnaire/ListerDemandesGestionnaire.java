package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresDemandes;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ControlePrixLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerDemandesRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeControle;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PerimetreControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;

import java.util.List;
import java.util.Optional;

/**
 * Demandes de crédit ou de charge de la portée de lecture (ADR 0101) : tout le tenant, les sites de la portée, ou les demandes émises
 * à son fournisseur pour un utilisateur rattaché (jamais un brouillon, jamais celles d'un autre fournisseur).
 */
public class ListerDemandesGestionnaire {

    private final ControlePrixLecture lecture;
    private final PorteeControle portee;

    public ListerDemandesGestionnaire(ControlePrixLecture lecture, PorteeControle portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Page<DemandeVue> traiter(ListerDemandesRequete requete) {
        PerimetreControle perimetre = portee.perimetre(PermissionControlePrix.LIRE);
        Optional<EtatAjustement> etat = CriteresDemandes.etat(requete.etat());
        Optional<FournisseurId> choisi = requete.fournisseur().map(FournisseurId::new);
        CriteresDemandes criteres = switch (perimetre) {
            case PerimetreControle.ToutLeTenant tenant -> new CriteresDemandes(etat, choisi, Optional.empty(), false);
            case PerimetreControle.DesSites sites -> new CriteresDemandes(etat, choisi, Optional.of(sites.sites()), false);
            case PerimetreControle.DuFournisseur sien -> new CriteresDemandes(etat, Optional.of(sien.fournisseur()), Optional.empty(), true);
        };
        if (perimetre instanceof PerimetreControle.DuFournisseur sien && choisi.filter(autre -> !autre.equals(sien.fournisseur())).isPresent()) {
            return new Page<>(List.of(), requete.pagination().page(), requete.pagination().taille(), 0);
        }
        return lecture.demandes(requete.locataire(), criteres, requete.pagination());
    }
}
