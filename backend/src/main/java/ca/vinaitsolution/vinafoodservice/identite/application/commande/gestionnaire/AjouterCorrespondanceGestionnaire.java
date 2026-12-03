package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.AjouterCorrespondanceCommande;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CorrespondanceGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.RoleIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CorrespondanceGroupeRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CorrespondanceGroupeId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;

/** Un groupe de l'annuaire donnera un rôle du tenant (DV-4.4, EF-31) ; le rôle doit exister dans le tenant. Journalisé (MT-05). */
public class AjouterCorrespondanceGestionnaire {

    public static final String CHAMP_GROUPE = "groupe";
    public static final String CHAMP_ROLE = "roleId";
    public static final String OBLIGATOIRE = "identite.annuaire.champ-obligatoire";

    private final CorrespondanceGroupeRepository correspondances;
    private final RoleRepository roles;
    private final GenerateurIdentifiant identifiants;

    public AjouterCorrespondanceGestionnaire(CorrespondanceGroupeRepository correspondances, RoleRepository roles,
                                             GenerateurIdentifiant identifiants) {
        this.correspondances = correspondances;
        this.roles = roles;
        this.identifiants = identifiants;
    }

    @ModificationConfiguration(domaine = "identite.correspondance-groupe.ajouter")
    public CorrespondanceGroupeId traiter(AjouterCorrespondanceCommande commande) {
        NomDistinctif groupe = NomDistinctif.lire(CHAMP_GROUPE, commande.groupe());
        if (commande.roleId() == null) {
            throw ValidationEchouee.surLeChamp(CHAMP_ROLE, OBLIGATOIRE);
        }
        RoleId role = new RoleId(commande.roleId());
        roles.charger(commande.locataire(), role).orElseThrow(RoleIntrouvable::new);
        CorrespondanceGroupeId id = new CorrespondanceGroupeId(identifiants.nouveau());
        correspondances.ajouter(new CorrespondanceGroupe(id, commande.locataire(), groupe, role));
        return id;
    }
}
