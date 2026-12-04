import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useRevoquerJetonScim } from "../../application/cas-utilisation/useFederation";
import type { GroupeProvisionne, ProtectionAdministration } from "../../domaine/modele/Federation";
import { SectionGroupesProvisionnes } from "../composant/SectionGroupesProvisionnes";
import { SectionJetonScim } from "../composant/SectionJetonScim";
import { SectionProtectionAdministration } from "../composant/SectionProtectionAdministration";
import { ModaleConfirmationRetrait } from "../modale/ModaleConfirmationRetrait";
import { ModaleEmissionJetonScim } from "../modale/ModaleEmissionJetonScim";
import { ModaleProtectionAdministration } from "../modale/ModaleProtectionAdministration";
import { ModaleRolesGroupe } from "../modale/ModaleRolesGroupe";

type Modale = { readonly nature: "emission"; readonly estRenouvellement: boolean } | { readonly nature: "revocation" }
  | { readonly nature: "roles"; readonly groupe: GroupeProvisionne }
  | { readonly nature: "protection"; readonly protection: ProtectionAdministration };

function Revocation({ onFermer }: { readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const revocation = useRevoquerJetonScim();
  return (
    <ModaleConfirmationRetrait titre={t("federation.scim.revocation.titre")} message={t("federation.scim.revocation.message")}
      action={t("federation.scim.revocation.confirmer")} erreur={revocation.error} enCours={revocation.isPending}
      onConfirmer={() => { revocation.mutate(undefined, { onSuccess: onFermer }); }} onFermer={onFermer} />
  );
}

function ModaleCourante({ modale, onFermer }: { readonly modale: Modale; readonly onFermer: () => void }) {
  switch (modale.nature) {
    case "emission":
      return <ModaleEmissionJetonScim estRenouvellement={modale.estRenouvellement} onFermer={onFermer} />;
    case "revocation":
      return <Revocation onFermer={onFermer} />;
    case "roles":
      return <ModaleRolesGroupe groupe={modale.groupe} onFermer={onFermer} />;
    case "protection":
      return <ModaleProtectionAdministration protection={modale.protection} onFermer={onFermer} />;
  }
}

interface Proprietes {
  /** `identite.administrer` : les écritures sont proposées (le serveur les refuse de toute façon sans elle). */
  readonly peutAdministrer: boolean;
}

/**
 * Fédération du tenant (VF-26, ENF-08 à ENF-10, ADR 0111) : jeton SCIM de l'application d'entreprise du client, groupes provisionnés
 * et leurs rôles, second facteur exigé pour l'administration. Lecture sous `identite.lire`.
 */
export function PageFederation({ peutAdministrer }: Proprietes) {
  const { t } = useTranslation();
  const [modale, setModale] = useState<Modale | null>(null);
  const si = <T,>(action: T): T | undefined => (peutAdministrer ? action : undefined);
  return (
    <main>
      <h1>{t("federation.titre")}</h1>
      <p>{t("federation.objet")}</p>
      <SectionJetonScim onEmettre={si((estRenouvellement: boolean) => { setModale({ nature: "emission", estRenouvellement }); })}
        onRevoquer={si(() => { setModale({ nature: "revocation" }); })} />
      <SectionGroupesProvisionnes onRoles={si((groupe: GroupeProvisionne) => { setModale({ nature: "roles", groupe }); })} />
      <SectionProtectionAdministration onModifier={si((protection: ProtectionAdministration) => { setModale({ nature: "protection", protection }); })} />
      {modale !== null && <ModaleCourante modale={modale} onFermer={() => { setModale(null); }} />}
    </main>
  );
}
