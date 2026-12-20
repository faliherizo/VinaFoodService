package ca.vinaitsolution.vinafoodservice.integration.infrastructure.comptable.adaptateur;

import ca.vinaitsolution.vinafoodservice.integration.application.port.PasserelleComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcritureSortanteVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ProfilOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CollectionsAbsentes;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ProfilODataRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChampOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CollectionOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NomOData;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.http.ClientODataComptable;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.http.ClientODataComptable.Chemin;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.http.ClientODataComptable.Session;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Plateforme d'intégration SAP BTP vers SAP S/4 en OData v4 (protocole {@value #CODE} ; ENF-04, I7 à I9 ; ADR 0161). La spécification du
 * client est inconnue (Q-06) : collections et champs sont lus du profil OData du tenant (VF-47, ADR 0175), dont le défaut reprend les
 * hypothèses de VF-27. Une valeur absente ou d'un autre type que prévu est rendue vide : la ligne ira en quarantaine avec son motif, sans
 * bloquer les autres. L'essai vérifie que chaque collection du profil figure dans le document {@code $metadata}.
 */
public class ConnecteurSapBtpAdaptateur implements PasserelleComptable {

    public static final String CODE = "sap-btp-odata";

    private final ClientODataComptable odata;
    private final ProfilODataRepository profils;

    public ConnecteurSapBtpAdaptateur(ClientODataComptable odata, ProfilODataRepository profils) {
        this.odata = odata;
        this.profils = profils;
    }

    @Override
    public CodeProtocole protocole() {
        return new CodeProtocole(CODE);
    }

    @Override
    public boolean exigeAdresse() {
        return true;
    }

    @Override
    public List<BudgetExterneVue> budgets(ConnecteurComptable connecteur, Optional<Instant> depuis) {
        Session session = session(connecteur);
        Noms noms = new Noms(session.profil());
        return odata.lire(session, chemin(session, CollectionOData.BUDGETS), depuis).stream().map(ligne -> new BudgetExterneVue(
                noms.texte(ligne, ChampOData.DOCUMENT), noms.texte(ligne, ChampOData.CENTRE_COUTS), noms.entier(ligne, ChampOData.EXERCICE),
                montants(noms.valeur(ligne, ChampOData.MONTANTS_MENSUELS)), noms.texte(ligne, ChampOData.DEVISE))).toList();
    }

    @Override
    public List<FactureExterneVue> factures(ConnecteurComptable connecteur, Optional<Instant> depuis) {
        Session session = session(connecteur);
        Noms noms = new Noms(session.profil());
        String lignes = session.profil().collection(CollectionOData.LIGNES_FACTURE).valeur();
        Chemin chemin = new Chemin(session.profil().collection(CollectionOData.FACTURES),
                Optional.of(session.profil().collection(CollectionOData.LIGNES_FACTURE)));
        return odata.lire(session, chemin, depuis).stream().map(ligne -> new FactureExterneVue(noms.texte(ligne, ChampOData.DOCUMENT),
                noms.texte(ligne, ChampOData.FOURNISSEUR), new FactureExterneVue.PieceFactureExterne(noms.texte(ligne,
                ChampOData.NUMERO_FACTURE), noms.date(ligne, ChampOData.DATE_FACTURE), noms.texte(ligne, ChampOData.COMMANDE),
                noms.texte(ligne, ChampOData.DEVISE)), articles(noms, ligne.path(lignes)))).toList();
    }

    @Override
    public List<PaiementExterneVue> paiements(ConnecteurComptable connecteur, Optional<Instant> depuis) {
        Session session = session(connecteur);
        Noms noms = new Noms(session.profil());
        return odata.lire(session, chemin(session, CollectionOData.PAIEMENTS), depuis).stream().map(ligne -> new PaiementExterneVue(
                noms.texte(ligne, ChampOData.DOCUMENT), noms.texte(ligne, ChampOData.FOURNISSEUR), noms.texte(ligne,
                ChampOData.NUMERO_FACTURE), noms.date(ligne, ChampOData.DATE_PAIEMENT), decimal(noms.valeur(ligne, ChampOData.MONTANT))))
                .toList();
    }

    @Override
    public void envoyer(ConnecteurComptable connecteur, EcritureSortanteVue ecriture) {
        Session session = session(connecteur);
        ProfilOData.Contenu profil = session.profil();
        Map<String, Object> ligne = new LinkedHashMap<>();
        ligne.put(profil.champ(ChampOData.REFERENCE).valeur(), ecriture.reference());
        ligne.put(profil.champ(ChampOData.NATURE).valeur(), ecriture.nature());
        ligne.put(profil.champ(ChampOData.CENTRE_COUTS).valeur(), ecriture.imputation().centreCouts());
        ligne.put(profil.champ(ChampOData.FOURNISSEUR).valeur(), ecriture.imputation().fournisseur());
        ligne.put(profil.champ(ChampOData.DATE_IMPUTATION).valeur(), ecriture.imputation().date().toString());
        ligne.put(profil.champ(ChampOData.MONTANT).valeur(), ecriture.somme().montant().toPlainString());
        ligne.put(profil.champ(ChampOData.DEVISE).valeur(), ecriture.somme().devise());
        odata.ecrire(session, profil.collection("ENGAGEMENT".equals(ecriture.nature()) ? CollectionOData.ENGAGEMENTS
                : CollectionOData.DEMANDES), ecriture.cleIdempotence(), ligne);
    }

    /** Jeton, document de métadonnées, puis chaque collection du profil : celles qu'il ne déclare pas sont nommées. */
    @Override
    public void tester(ConnecteurComptable connecteur) {
        Session session = session(connecteur);
        String metadonnees = odata.metadonnees(session);
        List<String> absentes = session.profil().collections().values().stream().map(NomOData::valeur)
                .filter(nom -> !Pattern.compile("(Name=\"" + nom + "\")|(\"" + nom + "\"\\s*:)").matcher(metadonnees).find()).sorted()
                .toList();
        if (!absentes.isEmpty()) {
            throw new CollectionsAbsentes(absentes);
        }
    }

    private Session session(ConnecteurComptable connecteur) {
        return new Session(connecteur, profils.charger(connecteur.locataire()).map(ProfilOData::contenu)
                .orElse(ProfilOData.Contenu.PAR_DEFAUT));
    }

    private static Chemin chemin(Session session, CollectionOData collection) {
        return new Chemin(session.profil().collection(collection), Optional.empty());
    }

    /** Lecture d'un champ logique d'une ligne par son nom distant. */
    private record Noms(ProfilOData.Contenu profil) {

        JsonNode valeur(JsonNode ligne, ChampOData champ) {
            return ligne.path(profil.champ(champ).valeur());
        }

        String texte(JsonNode ligne, ChampOData champ) {
            JsonNode valeur = valeur(ligne, champ);
            return valeur.isString() ? valeur.asString() : null;
        }

        int entier(JsonNode ligne, ChampOData champ) {
            JsonNode valeur = valeur(ligne, champ);
            return valeur.isInt() ? valeur.intValue() : 0;
        }

        LocalDate date(JsonNode ligne, ChampOData champ) {
            try {
                return Optional.ofNullable(texte(ligne, champ)).map(LocalDate::parse).orElse(null);
            } catch (DateTimeParseException illisible) {
                return null;
            }
        }
    }

    private static List<FactureExterneVue.ArticleFactureExterne> articles(Noms noms, JsonNode articles) {
        List<FactureExterneVue.ArticleFactureExterne> lus = new ArrayList<>();
        for (JsonNode article : articles) {
            lus.add(new FactureExterneVue.ArticleFactureExterne(noms.texte(article, ChampOData.ARTICLE),
                    decimal(noms.valeur(article, ChampOData.QUANTITE)), decimal(noms.valeur(article, ChampOData.PRIX_NET))));
        }
        return lus;
    }

    private static List<BigDecimal> montants(JsonNode montants) {
        List<BigDecimal> lus = new ArrayList<>();
        montants.forEach(montant -> lus.add(decimal(montant)));
        return lus;
    }

    /** Décimal OData : nombre JSON, ou texte (en-tête {@code IEEE754Compatible=true}) ; autre chose : absent. */
    private static BigDecimal decimal(JsonNode valeur) {
        if (valeur.isNumber()) {
            return valeur.decimalValue();
        }
        try {
            return valeur.isString() ? new BigDecimal(valeur.asString()) : null;
        } catch (NumberFormatException illisible) {
            return null;
        }
    }
}
