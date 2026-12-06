package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.PreparerCommandeCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.FournisseursApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.OffresFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.SitesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.CalculDesBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandePrepareeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.FournisseurSansContrat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.NumerosCommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.service.PreparationLignes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LigneCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OffreFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Prépare la commande d'un site à un fournisseur (VF-09, EF-36) : les besoins nets de la période qui ont une offre chez ce fournisseur,
 * chacun proposé en unités de commande. Le fournisseur doit desservir le site au jour de la livraison (contrat non échu), sinon
 * refus écrit. La commande naît en brouillon, version 0, numérotée dans l'année.
 */
public class PreparerCommandeGestionnaire {

    public static final String FOURNISSEUR_REQUIS = "approvisionnement.commande.fournisseur-requis";
    public static final String LIVRAISON_INVALIDE = "approvisionnement.commande.livraison-invalide";

    private final Sources sources;
    private final Ecriture ecriture;
    private final Services services;

    /** Besoins, offres, fournisseurs et sites. */
    public record Sources(CalculDesBesoins besoins, OffresFournisseur offres, FournisseursApprovisionnement fournisseurs,
                          SitesApprovisionnement sites) {
    }

    /** Préparation des lignes, numérotation et enregistrement. */
    public record Ecriture(PreparationLignes preparation, NumerosCommandeRepository numeros, CommandeRepository commandes) {
    }

    /** Portée, horloge et identifiants injectés. */
    public record Services(PorteeUtilisateur portee, Horloge horloge, GenerateurIdentifiant generateur) {
    }

    public PreparerCommandeGestionnaire(Sources sources, Ecriture ecriture, Services services) {
        this.sources = sources;
        this.ecriture = ecriture;
        this.services = services;
    }

    public CommandePrepareeVue traiter(PreparerCommandeCommande commande) {
        exigerSite(commande);
        Saisie saisie = valider(commande.demande());
        if (sources.fournisseurs().desservant(commande.locataire(), commande.site(), saisie.livraison()).stream()
                .noneMatch(fournisseur -> fournisseur.id().equals(saisie.fournisseur().valeur()))) {
            throw new FournisseurSansContrat();
        }
        List<LigneCommandeFournisseur> lignes = lignes(commande, saisie);
        CommandeFournisseur.exigerLignes(lignes);
        int annee = services.horloge().aujourdhui().getYear();
        NumeroCommandeFournisseur numero = NumeroCommandeFournisseur.de(annee, ecriture.numeros().prochain(commande.locataire(), annee));
        CommandeFournisseur preparee = CommandeFournisseur.preparer(new CommandeId(services.generateur().nouveau()), commande.locataire(),
                new CommandeFournisseur.Entete(numero, commande.site(), saisie.fournisseur(), new CommandeFournisseur.Livraison(saisie.periode(), saisie.livraison())),
                new CommandeFournisseur.Preparation(new Acte(commande.auteur(), services.horloge().maintenant()), lignes));
        ecriture.commandes().ajouter(preparee);
        return new CommandePrepareeVue(preparee.id().valeur(), numero.valeur(), 0);
    }

    /** Besoins nets de la période, commandés chez ce fournisseur aux offres en vigueur le jour de la livraison. */
    private List<LigneCommandeFournisseur> lignes(PreparerCommandeCommande commande, Saisie saisie) {
        List<Besoin> besoins = sources.besoins().calculer(commande.locataire(), commande.site(), saisie.periode(),
                services.horloge().aujourdhui()).rapport().besoins();
        Set<DenreeId> nets = besoins.stream().filter(besoin -> besoin.net().signum() > 0).map(Besoin::denree).collect(Collectors.toSet());
        Map<DenreeId, List<OffreFournisseur>> offres = nets.isEmpty() ? Map.of()
                : sources.offres().offres(commande.locataire(), saisie.fournisseur(), nets, saisie.livraison());
        return ecriture.preparation().lignes(besoins, offres);
    }

    private void exigerSite(PreparerCommandeCommande commande) {
        if (!services.portee().autorise(PermissionApprovisionnement.ECRIRE.code(), commande.site().valeur().toString())
                || sources.sites().site(commande.locataire(), commande.site()).isEmpty()) {
            throw new SiteIntrouvable();
        }
    }

    /** Saisie validée : fournisseur, période et livraison. */
    private record Saisie(FournisseurId fournisseur, PeriodeBesoins periode, LocalDate livraison) {
    }

    private Saisie valider(PreparerCommandeCommande.Demande demande) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        if (demande.fournisseur().isEmpty()) {
            erreurs.add(new ErreurChamp("fournisseurId", FOURNISSEUR_REQUIS));
        }
        Optional<LocalDate> livraison = demande.livraisonLe().filter(jour -> !jour.isBefore(services.horloge().aujourdhui()));
        if (livraison.isEmpty()) {
            erreurs.add(new ErreurChamp("livraisonLe", LIVRAISON_INVALIDE));
        }
        Optional<PeriodeBesoins> periode = periode(demande, erreurs);
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        return new Saisie(demande.fournisseur().orElseThrow(), periode.orElseThrow(), livraison.orElseThrow());
    }

    private static Optional<PeriodeBesoins> periode(PreparerCommandeCommande.Demande demande, List<ErreurChamp> erreurs) {
        try {
            return Optional.of(new PeriodeBesoins(demande.du(), demande.au()));
        } catch (ValidationEchouee invalide) {
            erreurs.addAll(invalide.erreurs());
            return Optional.empty();
        }
    }
}
