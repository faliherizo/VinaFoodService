package ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.DefinirCeduleCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SitesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Cedule;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.ContingentIntrouvable;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.PlafondCedulesAtteint;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.CeduleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ContingentRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CeduleId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PermissionPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Rotation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Définit la cédule d'un contingent sur un site ouvert du tenant et de la portée de l'utilisatrice (VF-07a, CA-2, CA-3) ; toutes
 * les erreurs sont rendues ensemble, par champ. Un site hors portée est refusé comme un site inconnu (aucune fuite d'existence).
 */
public class DefinirCeduleGestionnaire {

    static final String SITE_INCONNU = "prevision.cedule.site-inconnu";
    static final String ARRIVEE_REQUISE = "prevision.cedule.premiere-arrivee-requise";

    private final Depots depots;
    private final SitesPrevision sites;
    private final PorteeUtilisateur portee;
    private final GenerateurIdentifiant generateur;

    /** Agrégats écrits ou consultés. */
    public record Depots(ContingentRepository contingents, CeduleRepository cedules) {
    }

    public DefinirCeduleGestionnaire(Depots depots, SitesPrevision sites, PorteeUtilisateur portee, GenerateurIdentifiant generateur) {
        this.depots = depots;
        this.sites = sites;
        this.portee = portee;
        this.generateur = generateur;
    }

    public CeduleId traiter(DefinirCeduleCommande commande) {
        depots.contingents().charger(commande.locataire(), commande.contingent()).orElseThrow(ContingentIntrouvable::new);
        DefinirCeduleCommande.Horaire horaire = commande.horaire();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SiteId> site = horaire.siteId().map(SiteId::new).filter(id -> estAccessible(commande.locataire(), id));
        if (site.isEmpty()) {
            erreurs.ajouter("siteId", SITE_INCONNU);
        }
        Optional<Rotation> rotation = erreurs.champ(() -> new Rotation(horaire.joursPresents(), horaire.joursAbsents()));
        Optional<LocalDate> arrivee = horaire.premiereArrivee();
        if (arrivee.isEmpty()) {
            erreurs.ajouter("premiereArrivee", ARRIVEE_REQUISE);
        }
        erreurs.verifier();
        if (depots.cedules().compterCedules(commande.locataire()) >= CeduleRepository.LIMITE) {
            throw new PlafondCedulesAtteint();
        }
        Cedule cedule = new Cedule(new CeduleId(generateur.nouveau()), commande.locataire(),
                new Cedule.Affectation(commande.contingent(), site.orElseThrow()), rotation.orElseThrow(), arrivee.orElseThrow());
        depots.cedules().ajouter(cedule);
        return cedule.id();
    }

    private boolean estAccessible(LocataireId locataire, SiteId site) {
        return portee.autorise(PermissionPrevision.ECRIRE.code(), site.valeur().toString()) && sites.estOuvert(locataire, site);
    }
}
