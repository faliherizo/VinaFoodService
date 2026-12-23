package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ModifierGroupeProvisionneCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ModifierGroupeProvisionneCommande.Operation;
import ca.vinaitsolution.vinafoodservice.identite.application.service.MembresProvisionnes;
import ca.vinaitsolution.vinafoodservice.identite.application.service.RecalculRolesProvisionnes;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.GroupeProvisionneIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Applique, dans l'ordre, les opérations du répertoire sur un groupe provisionné (ENF-09) ; les rôles de fédération de chaque
 * personne entrée ou sortie sont recalculés : un retrait du groupe retire ses rôles dès la requête suivante.
 */
public class ModifierGroupeProvisionneGestionnaire {

    private final GroupeProvisionneRepository groupes;
    private final MembresProvisionnes membres;
    private final RecalculRolesProvisionnes recalcul;

    public ModifierGroupeProvisionneGestionnaire(GroupeProvisionneRepository groupes, MembresProvisionnes membres,
                                                 RecalculRolesProvisionnes recalcul) {
        this.groupes = groupes;
        this.membres = membres;
        this.recalcul = recalcul;
    }

    @ModificationConfiguration(domaine = "identite.groupe-provisionne.modifier", objet = "groupe")
    public void traiter(ModifierGroupeProvisionneCommande commande) {
        GroupeProvisionne groupe = groupes.charger(commande.locataire(), commande.groupe())
                .orElseThrow(GroupeProvisionneIntrouvable::new);
        Set<UtilisateurId> concernes = new HashSet<>(groupe.membres());
        commande.operations().forEach(operation -> appliquer(commande, groupe, operation));
        concernes.addAll(groupe.membres());
        groupes.mettreAJour(groupe);
        recalcul.recalculer(commande.locataire(), concernes);
    }

    private void appliquer(ModifierGroupeProvisionneCommande commande, GroupeProvisionne groupe, Operation operation) {
        Runnable application = switch (operation.nature()) {
            case AJOUTER_MEMBRES -> () -> groupe.ajouterMembres(membres.verifier(commande.locataire(), operation.membres()));
            case RETIRER_MEMBRES -> () -> groupe.retirerMembres(operation.membres().stream().map(UtilisateurId::new).toList());
            case REMPLACER_MEMBRES -> () -> groupe.remplacerMembres(membres.verifier(commande.locataire(), operation.membres()));
            case RENOMMER -> () -> groupe.decrire(new GroupeProvisionne.Description(new NomGroupe(operation.valeur()),
                    groupe.description().identifiantExterne()));
            case CHANGER_IDENTIFIANT_EXTERNE -> () -> groupe.decrire(new GroupeProvisionne.Description(groupe.description().nom(),
                    Optional.ofNullable(operation.valeur()).map(IdentifiantExterneScim::new)));
        };
        application.run();
    }
}
