import { useTranslation } from "react-i18next";
import { formaterDateCivile, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import type { FacteurExplicatif, LignePrevision, TypePrevision } from "../../domaine/modele/Prevision";
import { ecartSigne, libelleType, pourcentageSigne } from "../../domaine/regle/prevision";

interface Proprietes {
  readonly ligne: LignePrevision;
  readonly types: readonly TypePrevision[];
  readonly repas: readonly TypePrevision[];
  readonly onFermer: () => void;
}

/** Valeur d'un facteur lisible : un ratio d'historique en pourcentage, un effectif ou un effet en nombre. */
function valeurLisible(facteur: FacteurExplicatif, langue: string): string {
  if (facteur.source === "HISTORIQUE") {
    return new Intl.NumberFormat(langue, { style: "percent", maximumFractionDigits: 1 }).format(facteur.valeur);
  }
  if (facteur.source === "TRAVAUX" || facteur.source === "EVENEMENT") {
    return pourcentageSigne(facteur.valeur, langue);
  }
  return formaterNombre(facteur.valeur, langue);
}

function LigneFacteur({ facteur, types }: { readonly facteur: FacteurExplicatif; readonly types: readonly TypePrevision[] }) {
  const { t, i18n } = useTranslation();
  const type = libelleType(types, facteur.typeId, i18n.language);
  return (
    <tr>
      <th scope="row">{type === "" ? t(`previsions.source.${facteur.source}`) : type}</th>
      <td className="nombre">{valeurLisible(facteur, i18n.language)}</td>
      <td className="nombre">{ecartSigne(facteur.effet, (valeur) => formaterNombre(valeur, i18n.language))}</td>
      <td>{t(`previsions.source.${facteur.source}`)}</td>
    </tr>
  );
}

/** « Pourquoi ce chiffre ? » (VF-16, ADR 0104) : intervalle, stratégie, repli éventuel et facteurs publiés par la prévision. */
export function ModalePourquoi({ ligne, types, repas, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const nombre = (valeur: number) => formaterNombre(valeur, i18n.language);
  return (
    <ModaleDialogue titre={t("previsions.pourquoiTitre")} onFermer={onFermer}>
      <p>{t("previsions.pourquoiResume", { repas: libelleType(repas, ligne.typeRepasId, i18n.language),
        date: formaterDateCivile(ligne.jour, i18n.language), prevision: nombre(ligne.prevision),
        minimum: nombre(ligne.minimum), maximum: nombre(ligne.maximum) })}</p>
      <p>{t("previsions.strategieLigne", { strategie: t(`previsions.strategie.${ligne.strategie}`) })}</p>
      {ligne.repli && <p role="note">{t("previsions.repli")}</p>}
      <table>
        <caption>{t("previsions.facteurs.legende")}</caption>
        <thead>
          <tr>
            <th scope="col">{t("previsions.facteurs.facteur")}</th>
            <th scope="col">{t("previsions.facteurs.valeur")}</th>
            <th scope="col">{t("previsions.facteurs.effet")}</th>
            <th scope="col">{t("previsions.facteurs.source")}</th>
          </tr>
        </thead>
        <tbody>
          {ligne.facteurs.map((facteur, rang) => <LigneFacteur key={`${facteur.source}-${String(rang)}`} facteur={facteur} types={types} />)}
        </tbody>
      </table>
    </ModaleDialogue>
  );
}
