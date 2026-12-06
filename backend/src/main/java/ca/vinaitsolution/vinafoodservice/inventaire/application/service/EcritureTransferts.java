package ca.vinaitsolution.vinafoodservice.inventaire.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.AjustementValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.MouvementInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.StockInsuffisant;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.TransfertDejaEcrit;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DemandeMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Jambes d'un transfert intersites au journal (VF-23 ; ADR 0123, 0124, 0134) : toutes les lignes d'une jambe sont écrites dans une
 * transaction, sous le verrou de son <strong>seul</strong> site. L'émetteur et le bénéficiaire ne sont jamais verrouillés dans la
 * même transaction (le transfert passe par « en transit ») : aucun ordre de prise entre deux verrous n'est donc à respecter.
 */
public class EcritureTransferts {

    private final DenreesInventaire denrees;
    private final EnvironnementEcriture environnement;

    /** Tenant, site, provenance (transfert, auteur, instant) et lignes d'une jambe. */
    public record Jambe(LocataireId locataire, SiteId site, Provenance provenance, List<Ligne> lignes) {

        public Jambe {
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(provenance, "provenance");
            lignes = List.copyOf(lignes);
        }
    }

    /** Transfert d'origine, personne qui agit, instant du mouvement. */
    public record Provenance(UUID transfert, Acteur auteur, Instant le) {
    }

    /** Denrée, quantité positive en unité principale, coût unitaire (exigé pour une entrée). */
    public record Ligne(DenreeId denree, BigDecimal quantite, Optional<BigDecimal> coutUnitaire) {
    }

    /** Ce que le journal a figé pour une denrée : quantité et valeur positives, coût unitaire retenu. */
    public record Ecrit(DenreeId denree, BigDecimal quantite, BigDecimal coutUnitaire, BigDecimal valeur) {
    }

    public EcritureTransferts(DenreesInventaire denrees, EnvironnementEcriture environnement) {
        this.denrees = denrees;
        this.environnement = environnement;
    }

    /**
     * @throws StockInsuffisant   si une quantité dépasse le théorique de sa denrée au site
     * @throws TransfertDejaEcrit si la sortie de ce transfert est déjà au journal
     */
    public List<Ecrit> sortir(Jambe jambe) {
        return ecrire(jambe, true);
    }

    /** @throws TransfertDejaEcrit si l'entrée de ce transfert est déjà au journal */
    public List<Ecrit> entrer(Jambe jambe) {
        return ecrire(jambe, false);
    }

    private List<Ecrit> ecrire(Jambe jambe, boolean estSortie) {
        Map<DenreeId, DenreeInventaireVue> connues = connues(jambe);
        Provenance provenance = jambe.provenance();
        Ecriture ecriture = new Ecriture(jambe.locataire(), jambe.site(), provenance.auteur(), provenance.le());
        OrigineMouvement origine = new OrigineMouvement(TypeOrigine.TRANSFERT, provenance.transfert());
        return environnement.serialisation().sousVerrou(jambe.locataire(), jambe.site(), () -> jambe.lignes().stream()
                .map(ligne -> ecrireLigne(ecriture, origine, ligne, new Contexte(connues.get(ligne.denree()), estSortie))).toList());
    }

    /** Denrée connue du catalogue et sens de la jambe. */
    private record Contexte(DenreeInventaireVue denree, boolean estSortie) {
    }

    private Ecrit ecrireLigne(Ecriture ecriture, OrigineMouvement origine, Ligne ligne, Contexte contexte) {
        EcritureMouvements journal = environnement.ecriture();
        if (journal.existe(ecriture.locataire(), ecriture.site(), origine, ligne.denree())) {
            throw new TransfertDejaEcrit();
        }
        Position position = journal.position(ecriture.locataire(), ecriture.site(), ligne.denree());
        if (contexte.estSortie() && position.quantite().compareTo(ligne.quantite()) < 0) {
            throw new StockInsuffisant();
        }
        BigDecimal signee = contexte.estSortie() ? ligne.quantite().negate() : ligne.quantite();
        DemandeMouvement demande = new DemandeMouvement(ligne.denree(), NatureMouvement.TRANSFERT, signee,
                contexte.denree().conversions().unitePrincipale(), contexte.estSortie() ? Optional.empty() : ligne.coutUnitaire(),
                DemandeMouvement.Justification.parOrigine(origine));
        MouvementInventaire ecrit = journal.ajouter(ecriture, demande, position);
        return new Ecrit(ligne.denree(), ligne.quantite(), ecrit.valorisation().coutUnitaire(), ecrit.valorisation().valeur().abs());
    }

    private Map<DenreeId, DenreeInventaireVue> connues(Jambe jambe) {
        Map<DenreeId, DenreeInventaireVue> connues = denrees.denrees(jambe.locataire(),
                jambe.lignes().stream().map(Ligne::denree).collect(Collectors.toSet()));
        boolean valide = jambe.lignes().stream().allMatch(ligne -> connues.containsKey(ligne.denree())
                && ligne.quantite().signum() > 0 && BornesQuantite.dansLesBornes(ligne.quantite()));
        if (!valide) {
            throw ValidationEchouee.surLeChamp("lignes", AjustementValidation.DENREE_INCONNUE);
        }
        return connues;
    }
}
