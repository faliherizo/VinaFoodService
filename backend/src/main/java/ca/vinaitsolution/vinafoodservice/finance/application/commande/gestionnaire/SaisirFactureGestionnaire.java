package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirFactureCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CommandesFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.port.FournisseursFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.service.TauxEnVigueur;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeControle;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CommandeFactureeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FactureSaisieVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.FactureSaisie;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.CommandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeRattachee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PerimetreControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Saisit une facture fournisseur (VF-21, EF-43 ; ADR 0147) : la commande envoyée qu'elle règle, lue dans l'approvisionnement, fixe le
 * fournisseur et le site, qui doivent être dans la portée de {@code finance.controle.saisir} ; chaque ligne nomme une denrée de cette
 * commande. Toutes les erreurs sont rendues ensemble ; le numéro est unique chez le fournisseur. Une facture dans une autre devise que
 * la devise de tenue enregistre le taux en vigueur à sa date ; sans taux, elle est refusée (VF-44, ADR 0172). La facture inscrite
 * publie {@link FactureSaisie}, que les budgets imputent hors de cette transaction (VF-22, ADR 0160).
 */
public class SaisirFactureGestionnaire {

    public static final String COMMANDE_REQUISE = "finance.facture.commande-requise";
    public static final String DENREE_INVALIDE = "finance.facture.denree-invalide";

    private final FactureRepository factures;
    private final Sources sources;
    private final Services services;

    /** Commandes de l'approvisionnement, noms des fournisseurs et taux de change en vigueur du tenant. */
    public record Sources(CommandesFacturation commandes, FournisseursFacturation fournisseurs, TauxEnVigueur taux) {
    }

    /** Portée, horloge, identifiants et publication des événements. */
    public record Services(PorteeControle portee, Horloge horloge, GenerateurIdentifiant identifiants, PublicateurEvenements evenements) {
    }

    public SaisirFactureGestionnaire(FactureRepository factures, Sources sources, Services services) {
        this.factures = factures;
        this.sources = sources;
        this.services = services;
    }

    public FactureSaisieVue traiter(SaisirFactureCommande commande) {
        PerimetreControle perimetre = services.portee().perimetre(PermissionControlePrix.SAISIR);
        String numeroCommande = commande.entete().commandeNumero().map(String::strip).filter(texte -> !texte.isEmpty())
                .orElseThrow(() -> ValidationEchouee.surLeChamp("commandeNumero", COMMANDE_REQUISE));
        CommandeFactureeVue achat = sources.commandes().commande(commande.locataire(), numeroCommande)
                .filter(trouvee -> perimetre.couvre(new FournisseurId(trouvee.fournisseurId()), new SiteId(trouvee.siteId())))
                .orElseThrow(CommandeIntrouvable::new);
        Instant maintenant = services.horloge().maintenant();
        List<ErreurChamp> erreurs = new ArrayList<>();
        Optional<NumeroFacture> numero = valeur(erreurs, () -> new NumeroFacture(commande.entete().numero().orElse(null)));
        Optional<Devise> devise = valeur(erreurs, () -> commande.entete().devise().map(Devise::new)
                .orElseGet(() -> sources.taux().tenue().de(commande.locataire())));
        FactureFournisseur.Saisie saisie = new FactureFournisseur.Saisie(new Acte(commande.auteur(), maintenant),
                LocalDate.ofInstant(maintenant, ZoneOffset.UTC), lignes(commande.lignes(), achat, erreurs));
        erreurs.addAll(FactureFournisseur.verifier(commande.entete().date(), saisie));
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        FournisseurId fournisseur = new FournisseurId(achat.fournisseurId());
        FactureFournisseur.Entete entete = new FactureFournisseur.Entete(new FactureFournisseur.Emission(numero.orElseThrow(),
                commande.entete().date().orElseThrow()), fournisseur,
                sources.fournisseurs().nom(commande.locataire(), fournisseur).orElse(numeroCommande), new SiteId(achat.siteId()),
                new CommandeRattachee(achat.id(), achat.numero()), devise.orElseThrow());
        FactureFournisseur facture = FactureFournisseur.saisir(new FactureFournisseur.Identite(new FactureId(services.identifiants()
                .nouveau()), commande.locataire()), entete, saisie, sources.taux().pour(commande.locataire(), entete.devise(),
                entete.emission().date()));
        factures.ajouter(facture);
        services.evenements().publier(new FactureSaisie(commande.locataire(), facture.id().valeur(), achat.id(),
                new FactureSaisie.Piece(numero.orElseThrow().valeur(), commande.entete().date().orElseThrow())));
        return new FactureSaisieVue(facture.id().valeur());
    }

    private static <T> Optional<T> valeur(List<ErreurChamp> erreurs, Supplier<T> valeur) {
        try {
            return Optional.of(valeur.get());
        } catch (ValidationEchouee erreur) {
            erreurs.addAll(erreur.erreurs());
            return Optional.empty();
        }
    }

    private static List<FactureFournisseur.LigneSaisie> lignes(List<SaisirFactureCommande.Ligne> lignes, CommandeFactureeVue achat,
                                                               List<ErreurChamp> erreurs) {
        Map<UUID, String> designations = achat.articles().stream()
                .collect(Collectors.toMap(CommandeFactureeVue.Article::denreeId, CommandeFactureeVue.Article::designation));
        List<FactureFournisseur.LigneSaisie> saisies = new ArrayList<>();
        for (int rang = 0; rang < lignes.size(); rang++) {
            SaisirFactureCommande.Ligne ligne = lignes.get(rang);
            Optional<UUID> denree = ligne.denree().filter(designations::containsKey);
            if (denree.isEmpty()) {
                erreurs.add(new ErreurChamp("lignes[" + rang + "].denreeId", DENREE_INVALIDE));
            }
            // Une denrée refusée garde son rang, sous un identifiant propre à ce rang, pour que les autres erreurs nomment la bonne ligne.
            UUID retenue = denree.orElse(new UUID(0, rang));
            saisies.add(new FactureFournisseur.LigneSaisie(new DenreeId(retenue), designations.getOrDefault(retenue, ""), ligne.quantite(),
                    ligne.prix()));
        }
        return saisies;
    }
}
