import { useTranslation } from "react-i18next";
import type { NotificationEnvoi } from "../../domaine/modele/Notification";

interface Proprietes {
  readonly notifications: readonly NotificationEnvoi[];
}

/** Notifications du tenant, de la plus récente à la plus ancienne : statut, tentatives et motif du dernier échec. */
export function BoiteEnvoi({ notifications }: Proprietes) {
  const { t, i18n } = useTranslation();
  const moment = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short", timeStyle: "medium" });
  return (
    <table>
      <caption>{t("notification.boite.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("notification.boite.preparee")}</th>
          <th scope="col">{t("notification.boite.type")}</th>
          <th scope="col">{t("notification.boite.destinataire")}</th>
          <th scope="col">{t("notification.boite.statut")}</th>
          <th scope="col">{t("notification.boite.tentatives")}</th>
          <th scope="col">{t("notification.boite.motif")}</th>
        </tr>
      </thead>
      <tbody>
        {notifications.map((notification) => (
          <tr key={notification.id}>
            <td>{moment.format(new Date(notification.preparee))}</td>
            <td>{t(`notification.type.${notification.type}`)}</td>
            <td>{notification.destinataire}</td>
            <td>{t(`notification.statut.${notification.statut}`)}</td>
            <td>{notification.tentatives}</td>
            <td>{notification.motif === null ? "—" : t(`notification.motif.${notification.motif}`)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
