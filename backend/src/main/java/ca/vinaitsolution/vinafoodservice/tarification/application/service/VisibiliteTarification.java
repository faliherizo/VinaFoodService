package ca.vinaitsolution.vinafoodservice.tarification.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ContratLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PerimetreTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

/**
 * Ce qu'un périmètre laisse voir (ADR 0139) : les listes de prix des fournisseurs visibles — le sien pour un fournisseur, ceux des
 * contrats non échus de ses sites pour un chef de site — et les contrats de ses sites. {@code Optional.empty()} : tout le tenant.
 */
public class VisibiliteTarification {

    private final ContratLecture contrats;
    private final Horloge horloge;

    public VisibiliteTarification(ContratLecture contrats, Horloge horloge) {
        this.contrats = contrats;
        this.horloge = horloge;
    }

    public Optional<Set<FournisseurId>> fournisseurs(LocataireId locataire, PerimetreTarification perimetre) {
        return switch (perimetre) {
            case PerimetreTarification.ToutLeTenant tout -> Optional.empty();
            case PerimetreTarification.DuFournisseur fournisseur -> Optional.of(Set.of(fournisseur.fournisseur()));
            case PerimetreTarification.DesSites sites ->
                    Optional.of(contrats.fournisseursDesservant(locataire, sites.sites(), horloge.aujourdhui()));
        };
    }

    /** @throws TarificationHorsPortee pour un fournisseur : ses contrats relèvent de son portail (VF-09) */
    public Optional<Set<SiteId>> sitesDesContrats(PerimetreTarification perimetre) {
        return switch (perimetre) {
            case PerimetreTarification.ToutLeTenant tout -> Optional.empty();
            case PerimetreTarification.DuFournisseur fournisseur -> throw new TarificationHorsPortee();
            case PerimetreTarification.DesSites sites -> Optional.of(sites.sites());
        };
    }

    /** La liste lue, si son fournisseur est visible du périmètre ; vide sinon (hors périmètre : introuvable, ADR 0139). */
    public Optional<ListePrixVue> liste(LocataireId locataire, PerimetreTarification perimetre, Optional<ListePrixVue> lue) {
        Optional<Set<FournisseurId>> visibles = fournisseurs(locataire, perimetre);
        return lue.filter(liste -> voit(visibles, new FournisseurId(liste.fournisseurId())));
    }

    /** Le fournisseur d'une liste est-il visible ? */
    public static boolean voit(Optional<Set<FournisseurId>> visibles, FournisseurId fournisseur) {
        return visibles.map(fournisseurs -> fournisseurs.contains(fournisseur)).orElse(true);
    }

    /** Un contrat qui dessert ces sites est-il visible ? */
    public static boolean voitUnDe(Optional<Set<SiteId>> visibles, Collection<SiteId> desservis) {
        return visibles.map(sites -> desservis.stream().anyMatch(sites::contains)).orElse(true);
    }
}
