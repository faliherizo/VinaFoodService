package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ContratLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PrixEnVigueur;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.TarifsPublies;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Publie aux autres modules, en identifiants bruts, les lectures de contrats et de prix en vigueur de la tarification. */
@Component
public class TarifsPubliesAdaptateur implements TarifsPublies {

    private final ContratLecture contrats;
    private final PrixEnVigueur prix;

    public TarifsPubliesAdaptateur(ContratLecture contrats, PrixEnVigueur prix) {
        this.contrats = contrats;
        this.prix = prix;
    }

    @Override
    public Set<UUID> fournisseursDesservant(LocataireId locataire, String site, LocalDate jour) {
        return contrats.fournisseursDesservant(locataire, Set.of(new SiteId(UUID.fromString(site))), jour).stream().map(FournisseurId::valeur)
                .collect(Collectors.toSet());
    }

    @Override
    public Map<UUID, Set<UUID>> fournisseursDesservantParSite(LocataireId locataire, Set<String> sites, LocalDate jour) {
        Set<SiteId> lus = sites.stream().flatMap(site -> site(site).stream()).collect(Collectors.toSet());
        return contrats.fournisseursParSite(locataire, lus, jour).entrySet().stream().collect(Collectors.toMap(
                entree -> entree.getKey().valeur(),
                entree -> entree.getValue().stream().map(FournisseurId::valeur).collect(Collectors.toSet())));
    }

    @Override
    public Map<UUID, BigDecimal> prixEnVigueur(LocataireId locataire, Set<UUID> articles, LocalDate jour) {
        return prix.prix(locataire, articles.stream().map(ArticleId::new).collect(Collectors.toSet()), jour).entrySet().stream()
                .collect(Collectors.toMap(entree -> entree.getKey().valeur(), entree -> entree.getValue().valeur()));
    }

    /** Un identifiant absent ou mal formé ne désigne aucun site : ignoré, jamais une exception. */
    private static Optional<SiteId> site(String texte) {
        if (texte == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(new SiteId(UUID.fromString(texte)));
        } catch (IllegalArgumentException malForme) {
            return Optional.empty();
        }
    }
}
