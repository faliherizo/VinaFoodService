package ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.LicencesActives;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.AttribuerOffreCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesConnus;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ModulesLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Offre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.OffreIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.PlafondLicencesDepasse;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ModulesLocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.OffreRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;

import java.util.Optional;

/**
 * Attribue une offre à un tenant (MT-10 b, règle 3) : refusée si ses licences actives dépassent le plafond ; désactive tout module
 * hors socle et hors modules inclus, avec effet à la requête suivante de ses utilisateurs (ADR 0019).
 */
public class AttribuerOffreGestionnaire {

    static final String OFFRE_OBLIGATOIRE = "locataire.offre.obligatoire";

    private final ModulesConnus connus;
    private final OffreRepository offres;
    private final ModulesLocataireRepository modules;
    private final LicencesActives licences;

    public AttribuerOffreGestionnaire(ModulesConnus connus, OffreRepository offres, ModulesLocataireRepository modules,
                                      LicencesActives licences) {
        this.connus = connus;
        this.offres = offres;
        this.modules = modules;
        this.licences = licences;
    }

    public void traiter(AttribuerOffreCommande commande) {
        OffreId id = Optional.ofNullable(commande.offre()).map(OffreId::new)
                .orElseThrow(() -> ValidationEchouee.surLeChamp("offre", OFFRE_OBLIGATOIRE));
        Offre offre = offres.charger(id).orElseThrow(OffreIntrouvable::new);
        ModulesLocataire actuels = modules.charger(commande.locataire()).orElseThrow(LocataireIntrouvable::new);
        if (offre.definition().quota().estDepassePar(licences.actives(commande.locataire()))) {
            throw new PlafondLicencesDepasse();
        }
        modules.enregistrer(actuels.souscrire(id, connus.politique().inactifsALAttribution(offre.definition().composition())));
    }
}
