package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerGroupeProvisionneCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.service.RecalculRolesProvisionnes;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.GroupeProvisionneIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;

/** Supprime un groupe provisionné (ENF-09) ; ses anciens membres perdent ses rôles dès la requête suivante. */
public class RetirerGroupeProvisionneGestionnaire {

    private final GroupeProvisionneRepository groupes;
    private final RecalculRolesProvisionnes recalcul;

    public RetirerGroupeProvisionneGestionnaire(GroupeProvisionneRepository groupes, RecalculRolesProvisionnes recalcul) {
        this.groupes = groupes;
        this.recalcul = recalcul;
    }

    @ModificationConfiguration(domaine = "identite.groupe-provisionne.retirer", objet = "groupe")
    public void traiter(RetirerGroupeProvisionneCommande commande) {
        GroupeProvisionne groupe = groupes.charger(commande.locataire(), commande.groupe())
                .orElseThrow(GroupeProvisionneIntrouvable::new);
        groupes.retirer(groupe);
        recalcul.recalculer(commande.locataire(), groupe.membres());
    }
}
