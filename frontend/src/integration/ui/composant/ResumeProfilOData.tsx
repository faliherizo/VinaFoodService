import { useTranslation } from "react-i18next";
import { CHAMPS_ODATA, COLLECTIONS_ODATA, type ProfilOData } from "../../domaine/modele/ConnecteurFinancier";

/** Noms distants d'un groupe (collections ou champs) : code logique traduit, nom distant en code. */
function TableauNoms({ titre, noms, prefixe }: { readonly titre: string; readonly noms: readonly (readonly [string, string])[];
  readonly prefixe: string }) {
  const { t } = useTranslation();
  return (
    <table>
      <caption>{titre}</caption>
      <thead>
        <tr><th scope="col">{t("integration.financier.profil.colonne.logique")}</th>
          <th scope="col">{t("integration.financier.profil.colonne.distant")}</th></tr>
      </thead>
      <tbody>
        {noms.map(([code, nom]) => (
          <tr key={code}><th scope="row">{t(`${prefixe}.${code}`)}</th><td><code>{nom}</code></td></tr>
        ))}
      </tbody>
    </table>
  );
}

/** Profil OData lu : version (ou défaut), filtre incrémental, envoi du secret, puis noms des collections et des champs. */
export function ResumeProfilOData({ profil }: { readonly profil: ProfilOData }) {
  const { t } = useTranslation();
  return (
    <>
      <dl className="resume">
        <dt>{t("integration.financier.profil.version")}</dt>
        <dd>{profil.version === 0 ? t("integration.financier.profil.parDefaut") : profil.version}</dd>
        <dt>{t("integration.financier.profil.filtreIncremental")}</dt>
        <dd><code>{profil.filtreIncremental}</code></dd>
        <dt>{t("integration.financier.profil.envoiSecret")}</dt>
        <dd>{t(`integration.financier.profil.envoi.${profil.envoiSecret}`)}</dd>
      </dl>
      <TableauNoms titre={t("integration.financier.profil.collections")} prefixe="integration.financier.profil.collection"
        noms={COLLECTIONS_ODATA.map((code) => [code, profil.collections[code]] as const)} />
      <TableauNoms titre={t("integration.financier.profil.champs")} prefixe="integration.financier.profil.champ"
        noms={CHAMPS_ODATA.map((code) => [code, profil.champs[code]] as const)} />
    </>
  );
}

