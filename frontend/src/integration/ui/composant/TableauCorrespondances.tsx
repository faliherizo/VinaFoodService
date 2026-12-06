import { useTranslation } from "react-i18next";
import { useObjetsInternes } from "../../application/cas-utilisation/useConnecteurFinancier";
import type { Correspondance } from "../../domaine/modele/ConnecteurFinancier";

const COLONNES: readonly string[] = ["type", "code", "interne", "actions"];

/** Nom de l'objet du tenant désigné ; une denrée (non listée) garde son identifiant. */
function NomInterne({ correspondance }: { readonly correspondance: Correspondance }) {
  const objets = useObjetsInternes(correspondance.type);
  const objet = objets.data?.find((candidat) => candidat.id === correspondance.interne);
  return <>{objet === undefined ? correspondance.interne : `${objet.code} — ${objet.nom}`}</>;
}

interface ProprietesRangee {
  readonly correspondance: Correspondance;
  readonly onRetirer?: ((correspondance: Correspondance) => void) | undefined;
}

function Rangee({ correspondance, onRetirer }: ProprietesRangee) {
  const { t } = useTranslation();
  const libelle = (cle: string) => t(`integration.financier.correspondances.colonne.${cle}`);
  return (
    <tr>
      <td data-libelle={libelle("type")}>{t(`integration.financier.correspondances.types.${correspondance.type}`)}</td>
      <td data-libelle={libelle("code")}>{correspondance.code}</td>
      <td data-libelle={libelle("interne")}><NomInterne correspondance={correspondance} /></td>
      <td data-libelle={libelle("actions")}>
        {onRetirer !== undefined && (
          <button type="button" onClick={() => onRetirer(correspondance)}
            aria-label={t("integration.financier.correspondances.retirerLe", { code: correspondance.code })}>
            {t("integration.financier.correspondances.retirer")}
          </button>
        )}
      </td>
    </tr>
  );
}

interface ProprietesTableau {
  readonly correspondances: readonly Correspondance[];
  readonly onRetirer?: ((correspondance: Correspondance) => void) | undefined;
}

/** Correspondances : type, code comptable, objet du tenant désigné ; « Retirer » si l'écriture est permise. */
export function TableauCorrespondances({ correspondances, onRetirer }: ProprietesTableau) {
  const { t } = useTranslation();
  return (
    <table className="tableau-empile">
      <thead><tr>{COLONNES.map((cle) => (
        <th key={cle} scope="col">{t(`integration.financier.correspondances.colonne.${cle}`)}</th>))}</tr></thead>
      <tbody>{correspondances.map((correspondance) => (
        <Rangee key={`${correspondance.type}-${correspondance.code}`} correspondance={correspondance} onRetirer={onRetirer} />))}</tbody>
    </table>
  );
}
