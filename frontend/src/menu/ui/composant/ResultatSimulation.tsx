import type { useTranslation } from "react-i18next";
import { formaterDateCivile, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { FacteurRecommandation } from "../../domaine/modele/Recommandation";
import type { IndicateurSimule, Simulation } from "../../domaine/modele/Simulation";
import { formaterEcart, formaterIndicateur, sensEcart, texteFacteurSimulation } from "../../domaine/regle/simulation";

type Traduction = ReturnType<typeof useTranslation>["t"];

interface ProprietesTraduites {
  readonly t: Traduction;
  readonly langue: string;
}

/** Écart signé, suivi de son sens écrit (WCAG 1.4.1 : jamais la seule couleur ni le seul signe). */
function texteEcart(indicateur: IndicateurSimule, { t, langue }: ProprietesTraduites): string {
  return t("menu.simulation.ecart", { ecart: formaterEcart(indicateur.code, indicateur.ecart, langue),
    sens: t(`menu.simulation.sens.${sensEcart(indicateur.ecart)}`) });
}

function TableauIndicateurs({ simulation, t, langue }: { readonly simulation: Simulation } & ProprietesTraduites) {
  const colonnes = { indicateur: t("menu.simulation.colonne.indicateur"), actuel: t("menu.simulation.colonne.actuel"),
    scenario: t("menu.simulation.colonne.scenario"), ecart: t("menu.simulation.colonne.ecart") };
  return (
    <table className="tableau-registre tableau-simulation">
      <caption>{t("menu.simulation.resultats")}</caption>
      <thead>
        <tr>{Object.values(colonnes).map((libelle) => <th key={libelle} scope="col">{libelle}</th>)}</tr>
      </thead>
      <tbody>
        {simulation.indicateurs.map((indicateur) => (
          <tr key={indicateur.code}>
            <th scope="row">{t(`menu.simulation.indicateur.${indicateur.code}`, { defaultValue: indicateur.code })}</th>
            <td data-libelle={colonnes.actuel} className="nombre">{formaterIndicateur(indicateur.code, indicateur.reference, langue)}</td>
            <td data-libelle={colonnes.scenario} className="nombre">{formaterIndicateur(indicateur.code, indicateur.scenario, langue)}</td>
            <td data-libelle={colonnes.ecart} className="nombre">{texteEcart(indicateur, { t, langue })}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** Nature écrite d'une variation ; celle des présences d'un seul contingent le nomme (VF-42). */
function natureDe(simulation: Simulation, variation: Simulation["variations"][number], t: ProprietesTraduites["t"]): string {
  const nature = t(`menu.simulation.nature.${variation.nature}`, { defaultValue: variation.nature });
  if (variation.contingentId === null) return nature;
  const contingent = simulation.contingents.find((present) => present.id === variation.contingentId)?.nom
    ?? t("menu.simulation.contingentInconnu");
  return t("menu.simulation.natureContingent", { nature, contingent });
}

/** Effet de chaque variation sur chaque indicateur, dans l'ordre d'application : leur somme fait l'écart (ADR 0151). */
function TableauEffets({ simulation, t, langue }: { readonly simulation: Simulation } & ProprietesTraduites) {
  if (simulation.variations.length === 0) return <p>{t("menu.simulation.sansVariation")}</p>;
  const titres = simulation.variations.map((variation) => t("menu.simulation.effetColonne", { rang: variation.rang,
    nature: natureDe(simulation, variation, t), repas: variation.repasTouches }));
  return (
    <table className="tableau-registre tableau-simulation">
      <caption>{t("menu.simulation.effets")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("menu.simulation.colonne.indicateur")}</th>
          {titres.map((titre) => <th key={titre} scope="col">{titre}</th>)}
        </tr>
      </thead>
      <tbody>
        {simulation.indicateurs.map((indicateur) => (
          <tr key={indicateur.code}>
            <th scope="row">{t(`menu.simulation.indicateur.${indicateur.code}`, { defaultValue: indicateur.code })}</th>
            {indicateur.effets.map((effet, rang) => (
              <td key={effet.rang} data-libelle={titres[rang]} className="nombre">{formaterEcart(indicateur.code, effet.effet, langue)}</td>
            ))}
          </tr>
        ))}
      </tbody>
    </table>
  );
}

function TableauMets({ simulation, t, langue }: { readonly simulation: Simulation } & ProprietesTraduites) {
  const colonnes = [t("menu.simulation.colonne.actuel"), t("menu.simulation.colonne.scenario")];
  return (
    <table className="tableau-registre tableau-simulation">
      <caption>{t("menu.simulation.portions")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("menu.simulation.colonne.mets")}</th>
          {colonnes.map((libelle) => <th key={libelle} scope="col">{libelle}</th>)}
        </tr>
      </thead>
      <tbody>
        {simulation.mets.map((mets) => (
          <tr key={mets.recetteId}>
            <th scope="row">{mets.nom ?? t("menu.simulation.metsSansNom")}</th>
            <td data-libelle={colonnes[0]} className="nombre">{formaterIndicateur("PORTIONS", mets.reference, langue)}</td>
            <td data-libelle={colonnes[1]} className="nombre">{formaterIndicateur("PORTIONS", mets.scenario, langue)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

function TableauDenrees({ simulation, t, langue }: { readonly simulation: Simulation } & ProprietesTraduites) {
  if (simulation.denrees.length === 0) return null;
  const cles = ["stock", "besoinActuel", "besoinScenario", "achatActuel", "achatScenario"] as const;
  const colonnes = cles.map((cle) => t(`menu.simulation.colonne.${cle}`));
  const quantite = (valeur: number) => formaterNombre(valeur, langue);
  return (
    <table className="tableau-registre tableau-simulation">
      <caption>{t("menu.simulation.denrees")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("menu.simulation.colonne.denree")}</th>
          {colonnes.map((libelle) => <th key={libelle} scope="col">{libelle}</th>)}
        </tr>
      </thead>
      <tbody>
        {simulation.denrees.map((denree) => (
          <tr key={denree.denreeId}>
            <th scope="row">{denree.nom ?? t("menu.simulation.denreeSansNom")}</th>
            {[denree.stock, denree.besoinReference, denree.besoinScenario, denree.achatReference, denree.achatScenario].map((valeur, rang) => (
              <td key={cles[rang]} data-libelle={colonnes[rang]} className="nombre">{quantite(valeur)}</td>
            ))}
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** Facteurs de la simulation (ADR 0104) ; un code inconnu du client s'écrit tel que publié. */
export function ListeFacteursSimulation({ facteurs, t, langue }: { readonly facteurs: readonly FacteurRecommandation[] } & ProprietesTraduites) {
  return (
    <ul>
      {facteurs.map((facteur, rang) => {
        const texte = texteFacteurSimulation(facteur, langue);
        const valeur = texte.estCode ? t(`menu.simulation.valeursFacteur.${texte.valeur}`, { defaultValue: texte.valeur }) : texte.valeur;
        return <li key={`${facteur.code}-${String(rang)}`}>{t(texte.cle, { valeur, defaultValue: `${facteur.code} : ${valeur}` })}</li>;
      })}
    </ul>
  );
}

interface Proprietes extends ProprietesTraduites {
  readonly simulation: Simulation;
}

/**
 * Résultats d'une simulation (maquette 10) : contexte et instant du calcul, indicateurs actuel / scénario / écart, effet de chaque
 * variation, portions par mets, besoins et achats par denrée, facteurs.
 */
export function ResultatSimulation({ simulation, t, langue }: Proprietes) {
  const partiel = simulation.partiels.coutReference || simulation.partiels.coutScenario || simulation.partiels.achatsReference
    || simulation.partiels.achatsScenario;
  return (
    <div className="resultat-simulation">
      <p>{t("menu.simulation.contexte", { etat: t(`menu.etat.${simulation.etat}`), version: simulation.version,
        du: formaterDateCivile(simulation.du, langue), au: formaterDateCivile(simulation.au, langue),
        calcule: new Intl.DateTimeFormat(langue, { dateStyle: "long", timeStyle: "short" }).format(new Date(simulation.calculeLe)) })}</p>
      {!simulation.montantsVisibles && <p>{t("menu.simulation.montantsMasques")}</p>}
      {partiel && <p>{t("menu.simulation.partiel")}</p>}
      <TableauIndicateurs simulation={simulation} t={t} langue={langue} />
      <TableauEffets simulation={simulation} t={t} langue={langue} />
      <TableauMets simulation={simulation} t={t} langue={langue} />
      <TableauDenrees simulation={simulation} t={t} langue={langue} />
      <h3>{t("menu.simulation.facteursTitre")}</h3>
      <ListeFacteursSimulation facteurs={simulation.facteurs} t={t} langue={langue} />
    </div>
  );
}
