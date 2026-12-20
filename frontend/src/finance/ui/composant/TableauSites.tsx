import { useTranslation } from "react-i18next";
import type { ConsommationSite } from "../../domaine/modele/Budgets";
import { useFormatDevise, useFormatJour } from "./useFormatsControle";
import { usePastilleEcart } from "./useFormatsBudgets";

/** Colonnes du tableau par site, partagées avec l'export CSV. */
export const COLONNES_SITES = ["site", "prestataire", "budget", "realise", "engage", "aPayer", "ecart"] as const;

const COLONNES_PARTS = ["site", "prestataire", "periode", "budget", "realise", "engage", "ecart"] as const;

/** Un site partagé : desservi par plusieurs prestataires dans l'exercice, ou portant des écritures qu'aucune période ne couvre. */
function estPartage(site: ConsommationSite): boolean {
  return site.parts.length > 1 || site.nonAttribue.realise !== 0 || site.nonAttribue.engage !== 0;
}

/** Ligne des écritures d'un site qu'aucune période de service ne couvre (ADR 0173). */
function LigneNonAttribuee({ site, devise, colonnes }: { readonly site: ConsommationSite; readonly devise: string;
  readonly colonnes: Record<(typeof COLONNES_PARTS)[number], string> }) {
  const { t } = useTranslation();
  const montant = useFormatDevise();
  return (
    <tr>
      <th scope="row" data-libelle={colonnes.site}>{site.siteNom}</th>
      <td data-libelle={colonnes.prestataire}>{t("budgets.parts.nonAttribue")}</td>
      <td data-libelle={colonnes.periode}>{t("budgets.parts.horsPeriode")}</td>
      <td data-libelle={colonnes.budget} className="montant">{montant(0, devise)}</td>
      <td data-libelle={colonnes.realise} className="montant">{montant(site.nonAttribue.realise, devise)}</td>
      <td data-libelle={colonnes.engage} className="montant">{montant(site.nonAttribue.engage, devise)}</td>
      <td data-libelle={colonnes.ecart}>{t("budgets.parts.sansEcart")}</td>
    </tr>
  );
}

/** Consommation par prestataire des sites partagés (VF-45) : la part de chacun sur sa période, puis les écritures non attribuées. */
export function TableauParts({ sites, devise }: { readonly sites: readonly ConsommationSite[]; readonly devise: string }) {
  const { t } = useTranslation();
  const montant = useFormatDevise();
  const jour = useFormatJour();
  const pastille = usePastilleEcart();
  const partages = sites.filter(estPartage);
  const colonnes = Object.fromEntries(COLONNES_PARTS.map((cle) => [cle, t(`budgets.parts.colonne.${cle}`)])) as Record<(typeof COLONNES_PARTS)[number], string>;
  if (partages.length === 0) return null;
  return (
    <table className="tableau-controle">
      <caption>{t("budgets.parts.titre")}</caption>
      <thead><tr>{COLONNES_PARTS.map((cle) => <th key={cle} scope="col">{colonnes[cle]}</th>)}</tr></thead>
      <tbody>
        {partages.flatMap((site) => [...site.parts.map((part) => (
          <tr key={part.budgetId}>
            <th scope="row" data-libelle={colonnes.site}>{site.siteNom}</th>
            <td data-libelle={colonnes.prestataire}>{part.prestataireNom}</td>
            <td data-libelle={colonnes.periode}>{t("budgets.periode", { du: jour(part.du), au: jour(part.au) })}</td>
            <td data-libelle={colonnes.budget} className="montant">{montant(part.budgetAnnuel, devise)}</td>
            <td data-libelle={colonnes.realise} className="montant">{montant(part.realise, devise)}</td>
            <td data-libelle={colonnes.engage} className="montant">{montant(part.engage, devise)}</td>
            <td data-libelle={colonnes.ecart}><span className={`pastille-ecart ${part.statut.toLowerCase()}`}>{pastille(part.ecartPourcentage, part.statut)}</span></td>
          </tr>
        )), <LigneNonAttribuee key={`${site.siteId}-non-attribue`} site={site} devise={devise} colonnes={colonnes} />])}
      </tbody>
    </table>
  );
}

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
