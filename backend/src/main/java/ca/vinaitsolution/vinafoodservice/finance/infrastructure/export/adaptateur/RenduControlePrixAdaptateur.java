package ca.vinaitsolution.vinafoodservice.finance.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.export.CelluleExport;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.export.FichierTableur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.export.TableExport;
import ca.vinaitsolution.vinafoodservice.finance.application.port.RenduControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ControleCompletVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LigneControleeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FacteursEcart;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Contrôle d'une semaine en CSV du socle (VF-41) : UTF-8 avec marque, point-virgule, cellule texte commençant par {@code = + - @}
 * neutralisée. Contexte (semaine, indicateurs) puis une ligne par ligne de facture contrôlée, ses facteurs en colonnes (ADR 0104).
 */
@Component
public class RenduControlePrixAdaptateur implements RenduControlePrix {

    private static final String PREFIXE = "finance.export.controle.";
    private static final List<String> COLONNES = List.of("facture", "date", "fournisseur", "site", "commande", "denree",
            "quantiteFacturee", "quantiteRecue", "prixFacture", "prixReference", "source", "ecartPrix", "ecartQuantite", "ecart",
            "devise", "statut", "suite", "demande");

    private final MessageSource messages;

    public RenduControlePrixAdaptateur(MessageSource messages) {
        this.messages = messages;
    }

    @Override
    public byte[] csv(ControleCompletVue controle, String langue) {
        Locale locale = Locale.forLanguageTag(langue);
        return FichierTableur.csv(new TableExport(texte("titre", locale), new TableExport.Contexte(texte("contexte", locale),
                contexte(controle, locale)), COLONNES.stream().map(colonne -> texte("colonne." + colonne, locale)).toList(),
                controle.lignes().stream().map(ligne -> ligne(ligne, locale)).toList()));
    }

    private List<List<String>> contexte(ControleCompletVue controle, Locale locale) {
        return List.of(List.of(texte("semaine", locale), controle.semaine().code() + " (" + controle.semaine().du() + " – "
                        + controle.semaine().au() + ")"),
                List.of(texte("facturesControlees", locale), String.valueOf(controle.indicateurs().facturesControlees())),
                List.of(texte("lignesEnEcart", locale), String.valueOf(controle.indicateurs().lignesEnEcart())),
                List.of(texte("montantEnEcart", locale), controle.indicateurs().montantEnEcart().toPlainString()));
    }

    private List<CelluleExport> ligne(LigneControleeVue ligne, Locale locale) {
        LigneControleeVue.Facture facture = ligne.facture();
        Optional<FacteursEcart> facteurs = ligne.controle().facteurs();
        return List.of(CelluleExport.de(facture.numero()), CelluleExport.de(facture.date().toString()),
                        CelluleExport.de(facture.fournisseur().nom()), CelluleExport.de(facture.site().nom()),
                        CelluleExport.de(facture.commandeNumero()), CelluleExport.de(ligne.article().designation()),
                        CelluleExport.nombre(ligne.article().quantiteFacturee()),
                        nombre(facteurs.map(trouves -> trouves.quantites().recue())),
                        CelluleExport.nombre(ligne.article().prixFacture()), nombre(facteurs.map(trouves -> trouves.prix().convenu())),
                        CelluleExport.de(facteurs.map(trouves -> texte("source." + trouves.prix().source().name(), locale)).orElse("")),
                        nombre(facteurs.map(FacteursEcart::ecartPrix)), nombre(facteurs.map(FacteursEcart::ecartQuantite)),
                        CelluleExport.nombre(ligne.controle().ecart()), CelluleExport.de(facture.devise()),
                        CelluleExport.de(texte("statut." + ligne.controle().statut().name(), locale)),
                        CelluleExport.de(ligne.controle().suite().map(suite -> texte("suite." + suite.name(), locale)).orElse("")),
                        CelluleExport.de(ligne.demande().map(LigneControleeVue.DemandeEnCours::numero).orElse("")));
    }

    private static CelluleExport nombre(Optional<BigDecimal> valeur) {
        return valeur.map(CelluleExport::nombre).orElseGet(() -> CelluleExport.de(""));
    }

    private String texte(String cle, Locale locale) {
        return messages.getMessage(PREFIXE + cle, null, locale);
    }
}
