import { useTranslation } from "react-i18next";
import type { AttestationDestruction as Attestation } from "../../domaine/modele/Locataire";

/** Attestation de destruction (MT-09 b) : approbateur, moment, expiration des sauvegardes, empreinte, décompte par table. */
export function AttestationDestruction({ attestation }: { readonly attestation: Attestation }) {
  const { t, i18n } = useTranslation();
  const moment = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short", timeStyle: "medium" });
  const jour = new Intl.DateTimeFormat(i18n.language, { dateStyle: "long" });
  return (
    <>
      <p role="status" className="statut-integre">{t("plateforme.destruction.executee", { total: attestation.total })}</p>
      <dl>
        <div><dt>{t("plateforme.destruction.approbateur")}</dt><dd>{attestation.approbateur}</dd></div>
        <div><dt>{t("plateforme.destruction.executeeLe")}</dt><dd>{moment.format(new Date(attestation.executeeLe))}</dd></div>
        <div><dt>{t("plateforme.destruction.sauvegardes")}</dt><dd>{jour.format(new Date(attestation.sauvegardesExpirentLe))}</dd></div>
        <div><dt>{t("plateforme.destruction.empreinte")}</dt><dd><code className="empreinte">{attestation.empreinte}</code></dd></div>
      </dl>
      <table>
        <caption>{t("plateforme.destruction.decompte")}</caption>
        <thead>
          <tr><th scope="col">{t("plateforme.destruction.table")}</th><th scope="col">{t("plateforme.destruction.lignes")}</th></tr>
        </thead>
        <tbody>
          {Object.entries(attestation.decompte).map(([table, lignes]) => (
            <tr key={table}><th scope="row"><code>{table}</code></th><td>{lignes}</td></tr>
          ))}
        </tbody>
      </table>
    </>
  );
}
