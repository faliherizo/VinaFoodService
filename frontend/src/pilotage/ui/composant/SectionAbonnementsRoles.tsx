import { useId, useState, type SyntheticEvent } from "react";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useAbonnementsRoles, useRemplacerAbonnementsRole } from "../../application/cas-utilisation/useAbonnementsAlertes";
import type { AbonnementsRoles, CibleAbonnement, RoleAbonne } from "../../domaine/modele/Alerte";
import { TYPES_ALERTE } from "../../domaine/regle/alertes";
import { sitesDuTenant } from "../../domaine/regle/abonnements";
import { GrilleCibles } from "./GrilleCibles";
import type { FormatsAlertes } from "./useFormatsAlertes";

interface ProprietesRole {
  readonly role: RoleAbonne;
  readonly abonnements: AbonnementsRoles;
  readonly formats: FormatsAlertes;
}

/** Cibles d'un rôle ; remonté au changement de rôle pour repartir de ses cibles enregistrées. */
function CiblesDuRole({ role, abonnements, formats }: ProprietesRole) {
  const { t } = formats;
  const remplacement = useRemplacerAbonnementsRole();
  const [cibles, setCibles] = useState<readonly CibleAbonnement[]>(role.cibles);
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    remplacement.mutate({ roleId: role.id, cibles });
  };
  return (
    <form onSubmit={enregistrer} noValidate>
      <GrilleCibles sites={sitesDuTenant(abonnements.sites)} tousTypes={TYPES_ALERTE}
        legendeTous={t("pilotage.alertes.abonnement.tousLesSites")} cibles={cibles} formats={formats}
        onChanger={(suivantes) => { setCibles(suivantes); remplacement.reset(); }} />
      {remplacement.error !== null && <AlerteErreur erreur={remplacement.error} />}
      {remplacement.isSuccess && <p role="status">{t("pilotage.alertes.abonnement.roleEnregistre", { role: role.nom })}</p>}
      <div className="actions">
        <button type="submit" className="principal" disabled={remplacement.isPending}>{t("pilotage.alertes.abonnement.enregistrerRole")}</button>
      </div>
    </form>
  );
}

function Choix({ abonnements, formats }: { readonly abonnements: AbonnementsRoles; readonly formats: FormatsAlertes }) {
  const { t } = formats;
  const id = useId();
  const [roleId, setRoleId] = useState(abonnements.roles[0]?.id ?? "");
  const role = abonnements.roles.find((candidat) => candidat.id === roleId);
  if (role === undefined) return <p>{t("pilotage.alertes.abonnement.aucunRole")}</p>;
  return (
    <>
      <div className="champ">
        <label htmlFor={id}>{t("pilotage.alertes.abonnement.role")}</label>
        <select id={id} value={roleId} onChange={(evenement) => { setRoleId(evenement.currentTarget.value); }}>
          {abonnements.roles.map((candidat) => <option key={candidat.id} value={candidat.id}>{candidat.nom}</option>)}
        </select>
      </div>
      <CiblesDuRole key={role.id} role={role} abonnements={abonnements} formats={formats} />
    </>
  );
}

/** Abonnements par rôle (VF-50) : chaque membre actif du rôle reçoit les avis de ses cibles, dans sa propre portée. */
export function SectionAbonnementsRoles({ formats }: { readonly formats: FormatsAlertes }) {
  const { t } = formats;
  const lecture = useAbonnementsRoles();
  return (
    <section aria-labelledby="titre-abonnements-roles" aria-busy={lecture.isPending} className="reglages-alertes">
      <h2 id="titre-abonnements-roles">{t("pilotage.alertes.abonnement.roles")}</h2>
      <p>{t("pilotage.alertes.abonnement.explicationRoles")}</p>
      {lecture.isPending && <p role="status">{t("commun.chargement")}</p>}
      {lecture.isError && <AlerteErreur erreur={lecture.error} />}
      {lecture.data !== undefined && <Choix abonnements={lecture.data} formats={formats} />}
    </section>
  );
}
