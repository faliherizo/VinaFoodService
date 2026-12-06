import { useTranslation } from "react-i18next";
import type { DetailTransfert, ReferencesFinance } from "../../domaine/modele/Finance";
import { nomSite } from "../../domaine/regle/transferts";
import { useFormatMontant, useFormatQuantite } from "./useFormats";

/** Résumé d'un transfert dans une modale : sites, envoi, lignes valorisées et valeur. */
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
      </dl>
      <ul className="lignes-detail">
        {detail.lignes.map((ligne) => (
          <li key={ligne.rang}>{`${ligne.objetNom} — ${quantite(ligne.quantite, ligne.uniteId)} — ${montant(ligne.valeur)}`}</li>
        ))}
      </ul>
    </>
  );
}
