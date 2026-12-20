import { useTranslation } from "react-i18next";
import type { ChargementComptable, ConnecteurFinancier } from "../../domaine/modele/ConnecteurFinancier";
import type { ResultatTirage } from "../../domaine/modele/Echanges";
import { etatConnecteurFinancier } from "../../domaine/regle/connecteurFinancier";
import { instantDe } from "../../domaine/regle/echanges";

/** Issue annoncée : un essai de connexion ou un chargement à la demande. */
export type Annonce = { readonly essai: ResultatTirage } | { readonly chargement: ChargementComptable };

/** Issue d'un essai ou d'un chargement, cause d'échec traduite. */
export function TexteAnnonce({ annonce }: { readonly annonce: Annonce }) {
  const { t } = useTranslation();
  const motif = (code: string | null) => (code === null ? "" : ` ${t(`commun.erreur.${code}`, { defaultValue: code })}`);
  if ("essai" in annonce) {
    const absentes = annonce.essai.absentes ?? [];
    return <p>{t(`integration.financier.essai.${annonce.essai.resultat}`) + motif(annonce.essai.code)
      + (absentes.length === 0 ? "" : ` ${t("integration.financier.essai.absentes", { liste: absentes.join(", ") })}`)}</p>;
  }
  const { chargement } = annonce;
  const type = t(`integration.financier.chargement.type.${chargement.type}`);
  return <p>{chargement.echec === null ? t("integration.financier.chargement.reussi", { ...chargement, type })
    : t("integration.financier.chargement.echoue", { type }) + motif(chargement.echec)}</p>;
}

/** État, stratégie, fraîcheur des données comptables (retard si l'échange suivant a échoué) et prochains chargements. */
export function ResumeConnecteurFinancier({ connecteur }: { readonly connecteur: ConnecteurFinancier }) {
  const { t, i18n } = useTranslation();
  const { reglage, sante, prochains, fraicheur } = connecteur;
  const instant = (valeur: string | null) => instantDe(valeur, i18n.language);
  const prochain = (valeur: string | null) => (valeur === null ? t("integration.financier.resume.aLaDemande") : instant(valeur));
  return (
    <dl className="resume">
      <dt>{t("integration.financier.resume.etat")}</dt>
      <dd>{t(`integration.financier.etat.${etatConnecteurFinancier(connecteur, new Date())}`)}
        {sante.dernierCode !== null && <> — {t(`commun.erreur.${sante.dernierCode}`, { defaultValue: sante.dernierCode })}</>}</dd>
      <dt>{t("integration.financier.resume.protocole")}</dt>
      <dd>{t(`integration.financier.protocoles.${reglage.protocole}`, { defaultValue: reglage.protocole })}</dd>
      <dt>{t("integration.financier.resume.fraicheur")}</dt>
      <dd>{fraicheur.dernierChargement === null ? t("integration.financier.resume.jamais") : instant(fraicheur.dernierChargement)}
        {fraicheur.enRetard && <> — {t("integration.financier.resume.enRetard", { le: instant(fraicheur.dernierEchec) })}</>}</dd>
      <dt>{t("integration.financier.resume.prochains")}</dt>
      <dd>{t("integration.financier.resume.prochainsDetail", { budgets: prochain(prochains.budgets), factures: prochain(prochains.factures),
        paiements: prochain(prochains.paiements) })}</dd>
    </dl>
  );
}
