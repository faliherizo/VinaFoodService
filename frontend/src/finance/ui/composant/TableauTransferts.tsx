import { useTranslation } from "react-i18next";
import type { ReferencesFinance, Transfert } from "../../domaine/modele/Finance";
import { autreSite, estAAnnuler, estADecider, estARecevoir, nomSite } from "../../domaine/regle/transferts";
import { useFormatMontant, useFormatQuantite } from "./useFormats";

export interface ActionsTransfert {
  /** Présente : le site bénéficiaire peut recevoir un transfert en transit. */
  readonly onRecevoir?: (transfert: Transfert) => void;
  /** Présente : un transfert du site émetteur qui attend l'approbation peut être approuvé ou refusé. */
  readonly onDecider?: (transfert: Transfert) => void;
  /** Présente : un transfert en transit peut être annulé par l'émetteur ou refusé à l'arrivée par le bénéficiaire. */
  readonly onAnnuler?: (transfert: Transfert) => void;
}

interface Proprietes {
  readonly transferts: readonly Transfert[];
  readonly siteId: string;
  readonly references: ReferencesFinance;
  readonly actions: ActionsTransfert;
}

/** Contenu en deux niveaux lus dans l'ordre : la nature, puis le premier objet, sa quantité et le nombre d'autres lignes. */
function Contenu({ transfert, references }: { readonly transfert: Transfert; readonly references: ReferencesFinance }) {
  const { t } = useTranslation();
  const quantite = useFormatQuantite(references.unites);
  const { contenu } = transfert;
  return (
    <>
      <span className="nature-transfert">{t(`finance.nature.${transfert.nature}`)}</span>
      <span className="objet-transfert">
        {`${contenu.premierObjet} — ${quantite(contenu.premiereQuantite, contenu.premiereUniteId)}`}
        {contenu.nombreLignes > 1 && ` ${t("finance.autresLignes", { count: contenu.nombreLignes - 1 })}`}
      </span>
    </>
  );
}

function Action({ transfert, siteId, actions }: { readonly transfert: Transfert; readonly siteId: string; readonly actions: ActionsTransfert }) {
  const { t } = useTranslation();
  const boutons = [
    { cle: "recevoir", action: estARecevoir(transfert, siteId) ? actions.onRecevoir : undefined },
    { cle: "decider", action: estADecider(transfert, siteId) ? actions.onDecider : undefined },
    { cle: "annuler", action: estAAnnuler(transfert, siteId) ? actions.onAnnuler : undefined },
  ].flatMap(({ cle, action }) => (action === undefined ? [] : [{ cle, action }]));
  if (boutons.length === 0) return null;
  return (
    <div className="actions-transfert">
      {boutons.map(({ cle, action }) => (
        <button key={cle} type="button" className={cle === "annuler" ? "bouton-danger" : undefined} onClick={() => action(transfert)}>
          {t(`finance.${cle}`, { numero: transfert.numero })}
        </button>
      ))}
    </div>
  );
}

/** Transferts d'un site ; à 390 px, chaque ligne devient une carte où l'en-tête de colonne précède chaque valeur. */
export function TableauTransferts({ transferts, siteId, references, actions }: Proprietes) {
  const { t } = useTranslation();
  const montant = useFormatMontant();
  const colonnes = { numero: t("finance.colonne.transfert"), site: t("finance.colonne.site"), contenu: t("finance.colonne.contenu"),
    valeur: t("finance.colonne.valeur"), charge: t("finance.colonne.charge"), etat: t("finance.colonne.etat"),
    actions: t("finance.colonne.actions") };
  return (
    <table className="tableau-transferts">
      <thead>
        <tr>{Object.entries(colonnes).map(([cle, libelle]) => <th key={cle} scope="col">{libelle}</th>)}</tr>
      </thead>
      <tbody>
        {transferts.map((transfert) => (
          <tr key={transfert.id}>
            <th scope="row" data-libelle={colonnes.numero}>{transfert.numero}</th>
            <td data-libelle={colonnes.site}>{nomSite(references.sites, autreSite(transfert, siteId))}</td>
            <td data-libelle={colonnes.contenu} className="contenu-transfert"><Contenu transfert={transfert} references={references} /></td>
            <td data-libelle={colonnes.valeur}>{montant(transfert.valeur)}</td>
            <td data-libelle={colonnes.charge}>{transfert.chargeInterne === null ? t("finance.aucuneCharge") : montant(transfert.chargeInterne)}</td>
            <td data-libelle={colonnes.etat}>{t(`finance.etat.${transfert.etat}`)}</td>
            <td data-libelle={colonnes.actions}><Action transfert={transfert} siteId={siteId} actions={actions} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
