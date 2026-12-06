import { useTranslation } from "react-i18next";
import type { Mouvement, ReferencesInventaire } from "../../domaine/modele/Inventaire";
import { formaterInstant } from "../../domaine/regle/quantites";
import { libelleReference } from "../../domaine/regle/references";
import { useFormatMontant } from "./useFormatMontant";
import { useQuantiteAvecUnite } from "./useLibelles";

interface Proprietes {
  readonly mouvements: readonly Mouvement[];
  readonly references: ReferencesInventaire;
}

/** Ce qui justifie le mouvement : le motif du tenant et son commentaire, ou l'origine (prise, réception, production…). */
function Justification({ mouvement, references }: { readonly mouvement: Mouvement; readonly references: ReferencesInventaire }) {
  const { t, i18n } = useTranslation();
  const parties = [
    mouvement.motifId === null ? null : libelleReference(references.motifs, mouvement.motifId, i18n.language),
    mouvement.commentaire,
    mouvement.origine === null ? null : t(`inventaire.origine.${mouvement.origine.type}`, { defaultValue: t("inventaire.origine.AUTRE") }),
  ].filter((partie): partie is string => partie !== null);
  return <>{parties.length === 0 ? "—" : parties.join(" · ")}</>;
}

function Ligne({ mouvement, references }: { readonly mouvement: Mouvement; readonly references: ReferencesInventaire }) {
  const { t, i18n } = useTranslation();
  const montant = useFormatMontant();
  const quantite = useQuantiteAvecUnite(references.unites);
  return (
    <tr>
      <th scope="row">{formaterInstant(mouvement.survenuLe, i18n.language)}</th>
      <td data-libelle={t("inventaire.mouvements.nature")}>{t(`inventaire.nature.${mouvement.nature}`)}</td>
      <td data-libelle={t("inventaire.mouvements.denree")}>{mouvement.nomDenree ?? t("inventaire.denreeInconnue")}</td>
      <td className="nombre" data-libelle={t("inventaire.mouvements.quantite")}>{quantite(mouvement.quantite, mouvement.uniteId, true)}</td>
      <td className="nombre" data-libelle={t("inventaire.mouvements.valeur")}>{montant(mouvement.valeur, true)}</td>
      <td data-libelle={t("inventaire.mouvements.justification")}><Justification mouvement={mouvement} references={references} /></td>
      <td data-libelle={t("inventaire.mouvements.auteur")}>{mouvement.auteur ?? t("inventaire.auteurInconnu")}</td>
    </tr>
  );
}

/** Journal des mouvements, en ajout seul, du plus récent au plus ancien ; quantités et valeurs écrites avec leur signe. */
export function TableauMouvements({ mouvements, references }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table className="tableau-empile tableau-inventaire">
      <caption>{t("inventaire.mouvements.legende")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("inventaire.mouvements.date")}</th>
          <th scope="col">{t("inventaire.mouvements.nature")}</th>
          <th scope="col">{t("inventaire.mouvements.denree")}</th>
          <th scope="col" className="nombre">{t("inventaire.mouvements.quantite")}</th>
          <th scope="col" className="nombre">{t("inventaire.mouvements.valeur")}</th>
          <th scope="col">{t("inventaire.mouvements.justification")}</th>
          <th scope="col">{t("inventaire.mouvements.auteur")}</th>
        </tr>
      </thead>
      <tbody>{mouvements.map((mouvement) => <Ligne key={mouvement.id} mouvement={mouvement} references={references} />)}</tbody>
    </table>
  );
}
