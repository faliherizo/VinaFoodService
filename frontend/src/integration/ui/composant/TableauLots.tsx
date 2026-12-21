import { useTranslation } from "react-i18next";
import type { LotReprise } from "../../domaine/modele/Reprise";
import { actionDuLot, jourDe, numeroLot } from "../../domaine/regle/reprise";

interface Proprietes {
  readonly lots: readonly LotReprise[];
  readonly onConsulter: (lot: LotReprise) => void;
  /** Absent : l'utilisateur n'a pas `integration.reprendre`, ni application ni rejeu ne sont proposés. */
  readonly onAppliquer?: ((lot: LotReprise) => void) | undefined;
}

type Colonnes = Readonly<Record<"lot" | "type" | "depose" | "lignes" | "rejetees" | "etat" | "actions", string>>;

interface ProprietesRangee extends Omit<Proprietes, "lots"> {
  readonly lot: LotReprise;
  readonly colonnes: Colonnes;
}

/** Un lot, chaque cellule portant son libellé de colonne (lecture empilée sur téléphone). */
function Rangee({ lot, colonnes, onConsulter, onAppliquer }: ProprietesRangee) {
  const { t, i18n } = useTranslation();
  const numero = numeroLot(lot.numero);
  const action = actionDuLot(lot.etat);
  return (
    <tr>
      <td data-libelle={colonnes.lot}>{numero}</td>
      <td data-libelle={colonnes.type}>
        {t(`integration.reprise.types.${lot.type}`, { defaultValue: lot.type })}
        {lot.dateOuverture !== null && <p>{t("integration.reprise.lots.ouvertLe", { date: lot.dateOuverture })}</p>}
      </td>
      <td data-libelle={colonnes.depose}>{jourDe(lot.deposeLe, i18n.language)}</td>
      <td data-libelle={colonnes.lignes}>{lot.lignes.total}</td>
      <td data-libelle={colonnes.rejetees}>{lot.lignes.rejetees}</td>
      <td data-libelle={colonnes.etat}>{t(`integration.reprise.etat.${lot.etat}`)}</td>
      <td data-libelle={colonnes.actions}>
        <div className="actions">
          <button type="button" onClick={() => onConsulter(lot)} aria-label={t("integration.reprise.lots.rapportDu", { numero })}>
            {t("integration.reprise.lots.rapport")}
          </button>
          {onAppliquer !== undefined && (
            <button type="button" onClick={() => onAppliquer(lot)} aria-label={t(`integration.reprise.lots.${action}Le`, { numero })}>
              {t(`integration.reprise.lots.${action}`)}
            </button>
          )}
        </div>
      </td>
    </tr>
  );
}

/** Lots de la page : type, jour du dépôt, lignes, rejetées et état écrits en texte, date d'ouverture sous le type ; « Rapport », puis « Appliquer » ou « Rejouer ». */
export function TableauLots({ lots, onConsulter, onAppliquer }: Proprietes) {
  const { t } = useTranslation();
  const colonnes: Colonnes = {
    lot: t("integration.reprise.lots.colonne.lot"), type: t("integration.reprise.lots.colonne.type"),
    depose: t("integration.reprise.lots.colonne.depose"), lignes: t("integration.reprise.lots.colonne.lignes"),
    rejetees: t("integration.reprise.lots.colonne.rejetees"), etat: t("integration.reprise.lots.colonne.etat"),
    actions: t("integration.reprise.lots.colonne.actions"),
  };
  return (
    <table className="tableau-empile">
      <thead>
        <tr>{Object.values(colonnes).map((libelle) => <th key={libelle} scope="col">{libelle}</th>)}</tr>
      </thead>
      <tbody>
        {lots.map((lot) => <Rangee key={lot.id} lot={lot} colonnes={colonnes} onConsulter={onConsulter} onAppliquer={onAppliquer} />)}
      </tbody>
    </table>
  );
}
