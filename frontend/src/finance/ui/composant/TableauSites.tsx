import { useTranslation } from "react-i18next";
import type { ConsommationSite } from "../../domaine/modele/Budgets";
import { useFormatDevise } from "./useFormatsControle";
import { usePastilleEcart } from "./useFormatsBudgets";

/** Colonnes du tableau par site, partagées avec l'export CSV. */
export const COLONNES_SITES = ["site", "prestataire", "budget", "realise", "engage", "aPayer", "ecart"] as const;

/** Information par site (EF-53) : prestataire, budget, réel, engagé, à payer et écart écrit en pastille ; à 390 px, une carte par site. */
export function TableauSites({ sites, devise }: { readonly sites: readonly ConsommationSite[]; readonly devise: string }) {
  const { t } = useTranslation();
  const montant = useFormatDevise();
  const pastille = usePastilleEcart();
  const colonnes = Object.fromEntries(COLONNES_SITES.map((cle) => [cle, t(`budgets.sites.colonne.${cle}`)])) as Record<(typeof COLONNES_SITES)[number], string>;
  if (sites.length === 0) return <p>{t("budgets.sites.vide")}</p>;
  return (
    <table className="tableau-controle">
      <caption className="visuellement-masque">{t("budgets.sites.titre")}</caption>
      <thead><tr>{COLONNES_SITES.map((cle) => <th key={cle} scope="col">{colonnes[cle]}</th>)}</tr></thead>
      <tbody>
        {sites.map((site) => (
          <tr key={site.siteId}>
            <th scope="row" data-libelle={colonnes.site}>{site.siteNom}</th>
            <td data-libelle={colonnes.prestataire}>{site.prestataireNom ?? t("budgets.sites.sansPrestataire")}</td>
            <td data-libelle={colonnes.budget} className="montant">{montant(site.budgetAnnuel, devise)}</td>
            <td data-libelle={colonnes.realise} className="montant">{montant(site.realise, devise)}</td>
            <td data-libelle={colonnes.engage} className="montant">{montant(site.engage, devise)}</td>
            <td data-libelle={colonnes.aPayer} className="montant">{montant(site.aPayer, devise)}</td>
            <td data-libelle={colonnes.ecart}><span className={`pastille-ecart ${site.statut.toLowerCase()}`}>{pastille(site.ecartPourcentage, site.statut)}</span></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
