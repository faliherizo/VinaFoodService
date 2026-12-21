import { useTranslation } from "react-i18next";
import type { DetailTransfert, LigneTransfert, ReferencesFinance } from "../../domaine/modele/Finance";
import { nomSite } from "../../domaine/regle/transferts";
import { useFormatMontant, useFormatQuantite } from "./useFormats";

/** Lots d'une ligne de denrée (VF-58) : numéro du fournisseur, quantité, péremption et congélation, pour un rappel éventuel. */
function LotsDeLigne({ ligne, references }: { readonly ligne: LigneTransfert; readonly references: ReferencesFinance }) {
  const { t } = useTranslation();
  const quantite = useFormatQuantite(references.unites);
  if (ligne.lots.length === 0) return null;
  return (
    <ul className="lots-detail" aria-label={t("finance.detail.lots")}>
      {ligne.lots.map((lot) => (
        <li key={lot.lotId}>
          {t("finance.detail.lot", { numero: lot.numero ?? t("finance.nouveau.lotSansNumero"), quantite: quantite(lot.quantite, ligne.uniteId),
            peremption: lot.peremption ?? t("finance.nouveau.sansPeremption") })}
          {lot.congeleLe !== null && `, ${t("finance.detail.congele", { date: lot.congeleLe })}`}
        </li>
      ))}
    </ul>
  );
}

/** Résumé d'un transfert dans une modale : sites, valeur, motif d'annulation, lignes valorisées et leurs lots. */
export function ResumeTransfert({ detail, references }: { readonly detail: DetailTransfert; readonly references: ReferencesFinance }) {
  const { t } = useTranslation();
  const montant = useFormatMontant();
  const quantite = useFormatQuantite(references.unites);
  const { transfert } = detail;
  return (
    <>
      <dl className="resume-transfert">
        <dt>{t("finance.detail.nature")}</dt><dd>{t(`finance.nature.${transfert.nature}`)}</dd>
        <dt>{t("finance.detail.emetteur")}</dt><dd>{nomSite(references.sites, transfert.siteEmetteurId)}</dd>
        <dt>{t("finance.detail.beneficiaire")}</dt><dd>{nomSite(references.sites, transfert.siteBeneficiaireId)}</dd>
        <dt>{t("finance.detail.valeur")}</dt><dd>{montant(transfert.valeur)}</dd>
        {detail.actes.motifAnnulation !== null && <>
          <dt>{t("finance.detail.motifAnnulation")}</dt><dd>{detail.actes.motifAnnulation}</dd>
        </>}
      </dl>
      <ul className="lignes-detail">
        {detail.lignes.map((ligne) => (
          <li key={ligne.rang}>
            {`${ligne.objetNom} — ${quantite(ligne.quantite, ligne.uniteId)} — ${montant(ligne.valeur)}`}
            <LotsDeLigne ligne={ligne} references={references} />
          </li>
        ))}
      </ul>
    </>
  );
}
