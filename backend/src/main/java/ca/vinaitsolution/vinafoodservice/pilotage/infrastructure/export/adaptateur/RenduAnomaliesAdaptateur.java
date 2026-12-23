package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.export.CelluleExport;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.export.FichierTableur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.export.TableExport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.RenduAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomalieVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomaliesFiltreesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Anomalies filtrées en CSV du socle (VF-83 ; hypothèse de travail sur Q-39) : UTF-8 avec marque, point-virgule, cellule texte
 * commençant par {@code = + - @}, une tabulation ou un retour neutralisée. Le contexte (critères, nombres, détecteurs indisponibles)
 * précède une ligne par anomalie : ses facteurs (libellé : valeur, ADR 0104 ; auteurs réduits à leurs rôles) et les analyses qu'elle
 * peut fausser. Les codes des types, états, gravités, natures, analyses et facteurs sont traduits ; un code de facteur sans libellé
 * reste écrit tel quel. Les colonnes sont celles de {@link #COLONNES}.
 */
@Component
public class RenduAnomaliesAdaptateur implements RenduAnomalies {

    private static final String PREFIXE = "pilotage.anomalies.export.";
    private static final List<String> COLONNES = List.of("gravite", "type", "etat", "site", "nature", "donnee", "jour", "facteurs",
            "faussees", "cle");
    /** Facteurs dont la valeur est elle-même un code à traduire : règle d'une saisie incohérente. */
    private static final Map<String, String> VALEURS_TRADUITES = Map.of("REGLE", "regle.");

    private final MessageSource messages;

    public RenduAnomaliesAdaptateur(MessageSource messages) {
        this.messages = messages;
    }

    @Override
    public byte[] csv(AnomaliesFiltreesVue anomalies, String langue) {
        Locale locale = Locale.forLanguageTag(langue);
        return FichierTableur.csv(new TableExport(texte("titre", locale), new TableExport.Contexte(texte("contexte", locale),
                contexte(anomalies, locale)), COLONNES.stream().map(colonne -> texte("colonne." + colonne, locale)).toList(),
                anomalies.anomalies().stream().map(anomalie -> ligne(anomalie, locale)).toList()));
    }

    private List<List<String>> contexte(AnomaliesFiltreesVue anomalies, Locale locale) {
        AnomaliesFiltreesVue.Criteres criteres = anomalies.criteres();
        return List.of(List.of(texte("depuis", locale), criteres.depuis().toString()),
                List.of(texte("site", locale), criteres.site().map(site -> nomSite(anomalies.sites(), site))
                        .orElseGet(() -> texte("tousLesSites", locale))),
                List.of(texte("type", locale), criteres.type().map(type -> texte("type." + type.name(), locale))
                        .orElseGet(() -> texte("tousLesTypes", locale))),
                List.of(texte("etat", locale), criteres.etat().map(etat -> texte("etat." + etat.name(), locale))
                        .orElseGet(() -> texte("ouvertes", locale))),
                List.of(texte("total", locale), String.valueOf(anomalies.anomalies().size())),
                List.of(texte("aExaminer", locale), String.valueOf(anomalies.aExaminer())),
                List.of(texte("indisponibles", locale), anomalies.indisponibles().isEmpty() ? texte("aucun", locale)
                        : anomalies.indisponibles().stream().sorted().collect(Collectors.joining(", "))));
    }

    private static String nomSite(List<SitePilotageVue> sites, UUID site) {
        return sites.stream().filter(lisible -> lisible.id().equals(site)).map(SitePilotageVue::nom).findFirst()
                .orElseGet(site::toString);
    }

    private List<CelluleExport> ligne(AnomalieVue vue, Locale locale) {
        Anomalie anomalie = vue.anomalie();
        return List.of(CelluleExport.de(texte("gravite." + anomalie.gravite().name(), locale)),
                CelluleExport.de(texte("type." + anomalie.type().name(), locale)),
                CelluleExport.de(texte("etat." + vue.etat().name(), locale)), CelluleExport.de(vue.nomSite()),
                CelluleExport.de(texte("nature." + anomalie.objet().nature().name(), locale)), CelluleExport.de(anomalie.objet().nom()),
                CelluleExport.de(anomalie.jour().toString()),
                CelluleExport.de(anomalie.facteurs().stream().map(facteur -> facteur(facteur, locale)).collect(Collectors.joining(" | "))),
                CelluleExport.de(anomalie.faussees().stream().map(Enum::name).sorted().map(analyse -> texte("analyse." + analyse, locale))
                        .collect(Collectors.joining(", "))),
                CelluleExport.de(anomalie.cle()));
    }

    private String facteur(Alerte.Facteur facteur, Locale locale) {
        String libelle = messages.getMessage(PREFIXE + "facteur." + facteur.code(), null, facteur.code(), locale);
        String prefixe = VALEURS_TRADUITES.get(facteur.code());
        String valeur = prefixe == null ? facteur.valeur()
                : messages.getMessage(PREFIXE + prefixe + facteur.valeur(), null, facteur.valeur(), locale);
        return messages.getMessage(PREFIXE + "paire", new Object[] {libelle, valeur}, locale);
    }

    private String texte(String cle, Locale locale) {
        return messages.getMessage(PREFIXE + cle, null, locale);
    }
}
