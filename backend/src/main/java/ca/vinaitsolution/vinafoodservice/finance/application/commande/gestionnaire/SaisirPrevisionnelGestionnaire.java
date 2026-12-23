package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirPrevisionnelCommande;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PeriodesPrestataire;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.SitesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PrevisionnelRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrestataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrevisionnelSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Inscrit le prévisionnel hebdomadaire d'un site saisi par son prestataire (VF-22, EF-52) : le site doit exister et être dans la portée
 * de {@code finance.previsionnel.saisir} ; la saisie la plus récente remplace le coût prévu calculé de la semaine. La saisie porte le
 * prestataire de la personne, résolu par le serveur (ADR 0195), qui n'écrit que les semaines où il dessert le site.
 */
public class SaisirPrevisionnelGestionnaire {

    private final PrevisionnelRepository previsionnels;
    private final SitesBudgets sites;
    private final Services services;

    /** Portée et horloge. */
    public record Services(PorteeBudgets portee, Horloge horloge) {
    }

    public SaisirPrevisionnelGestionnaire(PrevisionnelRepository previsionnels, SitesBudgets sites, Services services) {
        this.previsionnels = previsionnels;
        this.sites = sites;
        this.services = services;
    }

    public void traiter(SaisirPrevisionnelCommande commande) {
        services.portee().sites(PermissionBudget.PREVISIONNEL);
        SiteId site = new SiteId(commande.site());
        if (!services.portee().couvre(PermissionBudget.PREVISIONNEL, site) || sites.sites().site(commande.locataire(), site).isEmpty()) {
            throw new SiteIntrouvable();
        }
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SemaineIso> semaine = erreurs.champ(() -> SemaineIso.lire(commande.semaine()));
        Optional<BigDecimal> montant = erreurs.champ(() -> PrevisionnelSaisi.exiger(commande.montant()));
        erreurs.verifier();
        Optional<PrestataireId> auteur = prestataireAuteur(commande.locataire(), site, semaine.orElseThrow());
        previsionnels.inscrire(commande.locataire(), new PrevisionnelSaisi(site, semaine.orElseThrow(), montant.orElseThrow(),
                new Acte(commande.auteur(), services.horloge().maintenant()), auteur));
    }

    /**
     * Prestataire de la personne, vide pour le donneur d'ordre ; une semaine où son prestataire ne dessert le site aucun jour lui est
     * introuvable, comme un site qu'il ne dessert pas.
     */
    private Optional<PrestataireId> prestataireAuteur(LocataireId locataire, SiteId site, SemaineIso semaine) {
        if (!(services.portee().part() instanceof PartBudget.DuPrestataire(UUID prestataire))) {
            return Optional.empty();
        }
        PeriodesPrestataire desservies = PeriodesPrestataire.desservies(sites.prestataires(), locataire, prestataire,
                new CriteresFenetre(semaine.du(), semaine.au(), Set.of(site)));
        if (!desservies.touche(site.valeur(), semaine.du(), semaine.au())) {
            throw new SiteIntrouvable();
        }
        return Optional.of(new PrestataireId(prestataire));
    }
}
