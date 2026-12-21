import { useId } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useLotsTransferables } from "../../application/cas-utilisation/useFinance";
import type { LotDesigne, LotTransfert } from "../../domaine/modele/Finance";
import { codeDuChamp, ErreurDeChamp } from "./ErreurDeChamp";

/** Quantités tapées par lot désigné, indexées par identifiant de lot ; un lot laissé vide n'est pas désigné. */
export type SaisieLots = Readonly<Record<string, string>>;

interface Proprietes {
  readonly siteId: string;
  readonly denreeId: string;
  readonly nom: string;
  readonly rang: number;
  readonly saisie: SaisieLots;
  readonly erreur: unknown;
  readonly onChanger: (saisie: SaisieLots) => void;
}

/** Lots envoyés au serveur, dans l'ordre de saisie : leur rang relie les erreurs `lignes[i].lots[j]` au champ du lot. */
export function lotsDesignes(saisie: SaisieLots): readonly LotDesigne[] {
  return Object.entries(saisie).filter(([, quantite]) => quantite.trim() !== "").map(([lotId, quantite]) => ({ lotId, quantite }));
}

/** Rang d'un lot parmi les lots désignés, ou -1 s'il n'est pas désigné. */
function rangDesigne(saisie: SaisieLots, lotId: string): number {
  return lotsDesignes(saisie).findIndex((lot) => lot.lotId === lotId);
}

function LotSaisi({ lot, champ, valeur, erreur, onChanger }: { readonly lot: LotTransfert; readonly champ: string; readonly valeur: string;
  readonly erreur: unknown; readonly onChanger: (valeur: string) => void }) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const format = new Intl.NumberFormat(i18n.language, { maximumFractionDigits: 3 });
  const codes = [codeDuChamp(erreur, `${champ}.lotId`), codeDuChamp(erreur, `${champ}.quantite`)];
  const enErreur = codes.some((code) => code !== undefined);
  const numero = lot.numero ?? t("finance.nouveau.lotSansNumero");
  return (
    <div className="champ">
      <label htmlFor={id}>{t("finance.nouveau.quantiteLot", { lot: numero })}</label>
      <input id={id} inputMode="decimal" value={valeur} onChange={(evenement) => onChanger(evenement.currentTarget.value)}
        aria-invalid={enErreur} aria-describedby={enErreur ? `${id}-erreur` : `${id}-aide`} />
      <p id={`${id}-aide`} className="aide">{t("finance.nouveau.lotDisponible", { quantite: format.format(lot.quantite),
        peremption: lot.peremption ?? t("finance.nouveau.sansPeremption") })}</p>
      <div id={`${id}-erreur`}>
        {codes.map((code, position) => <ErreurDeChamp key={position} id={`${id}-erreur-${String(position)}`} code={code} />)}
      </div>
    </div>
  );
}

/** Choix des lots d'une ligne de denrée (VF-58) : sans lot choisi, le serveur sort d'abord ce qui périme le plus tôt. */
export function LotsDeLaLigne({ siteId, denreeId, nom, rang, saisie, erreur, onChanger }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const lecture = useLotsTransferables(siteId, denreeId, true);
  const lots = lecture.data ?? [];
  const codeLigne = codeDuChamp(erreur, `lignes[${String(rang)}].lots`);
  return (
    <fieldset className="lots-transfert" aria-describedby={`${id}-aide`}>
      <legend>{t("finance.nouveau.lots", { nom })}</legend>
      <p id={`${id}-aide`} className="aide">{t("finance.nouveau.aideLots")}</p>
      {lecture.isError && <AlerteErreur erreur={lecture.error} />}
      {lecture.data !== undefined && lots.length === 0 && <p>{t("finance.nouveau.aucunLot")}</p>}
      {lots.map((lot) => (
        <LotSaisi key={lot.lotId} lot={lot} valeur={saisie[lot.lotId] ?? ""} erreur={erreur}
          champ={`lignes[${String(rang)}].lots[${String(rangDesigne(saisie, lot.lotId))}]`}
          onChanger={(valeur) => onChanger({ ...saisie, [lot.lotId]: valeur })} />
      ))}
      <ErreurDeChamp id={`${id}-erreur`} code={codeLigne} />
    </fieldset>
  );
}
