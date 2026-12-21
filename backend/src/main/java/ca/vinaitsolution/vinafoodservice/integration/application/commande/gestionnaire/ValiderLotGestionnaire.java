package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ValiderLotCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.port.UniteDeTravailReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.service.CiblesReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.service.LectureLot;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.OptionsRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.LotReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.LotRepriseRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuLot;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Trace;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeReprise;

import java.util.List;
import java.util.Optional;

/**
 * Valide un lot de reprise sans rien écrire dans les modules cibles (VF-29, EF-59) : le fichier est contrôlé aux frontières selon
 * le gabarit du type, chaque ligne reçoit son verdict du module cible, et le lot s'enregistre avec son rapport. Un fichier refusé
 * entier (taille, encodage, en-tête, nombre de lignes) n'est pas conservé : son contenu n'est pas sûr (400).
 */
public class ValiderLotGestionnaire {

    static final String CHAMP_DATE = "dateOuverture";
    static final String DATE_SANS_OBJET = "integration.reprise.date-ouverture.sans-objet";

    private final CiblesReprise cibles;
    private final PorteeReprise portee;
    private final Outils outils;

    /**
     * Dépôt des lots, identifiants, horloge et transaction : le numéro du lot est tiré et le lot ajouté dans une même transaction,
     * pour que deux dépôts simultanés du tenant ne reçoivent pas le même numéro.
     */
    public record Outils(LotRepriseRepository lots, GenerateurIdentifiant generateur, Horloge horloge, UniteDeTravailReprise transaction) {
    }

    public ValiderLotGestionnaire(CiblesReprise cibles, PorteeReprise portee, Outils outils) {
        this.cibles = cibles;
        this.portee = portee;
        this.outils = outils;
    }

    @ModificationConfiguration(domaine = "integration.reprise.valider")
    public LotRepriseId traiter(ValiderLotCommande commande) {
        portee.exigerToutLeTenant(PermissionIntegration.REPRENDRE);
        ErreursValidation erreurs = new ErreursValidation();
        Optional<TypeReprise> type = erreurs.champ(() -> new TypeReprise(commande.depot().type().orElse(null)));
        Optional<CibleReprise> cible = type.flatMap(lu -> erreurs.champ(() -> cibles.exiger(lu)));
        Optional<List<LigneRepriseVue>> lignes = cible.flatMap(trouvee -> erreurs.champ(() -> LectureLot.lignes(commande.depot().fichier(),
                trouvee.gabarit())));
        if (commande.depot().dateOuverture().isPresent() && cible.filter(trouvee -> !trouvee.gabarit().estDate()).isPresent()) {
            erreurs.ajouter(CHAMP_DATE, DATE_SANS_OBJET);
        }
        erreurs.verifier();
        return outils.transaction().executer(() -> {
            LotReprise lot = LotReprise.valide(new LotReprise.Identite(new LotRepriseId(outils.generateur().nouveau()),
                            commande.locataire(), outils.lots().prochainNumero(commande.locataire())),
                    new LotReprise.Depot(new ContenuLot(type.orElseThrow(), commande.depot().activer(), commande.depot().dateOuverture(),
                            commande.depot().fichier()),
                            new Trace(commande.auteur(), outils.horloge().maintenant())),
                    LectureLot.verdicts(lignes.orElseThrow(), cible.orElseThrow().valider(commande.locataire(), lignes.orElseThrow(),
                            new OptionsRepriseVue(commande.depot().activer(), commande.depot().dateOuverture()))));
            outils.lots().ajouter(lot);
            return lot.id();
        });
    }
}
