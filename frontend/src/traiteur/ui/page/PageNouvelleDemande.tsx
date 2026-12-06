import { useTranslation } from "react-i18next";
import { Link, useNavigate } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useDeposerDemande, useReferencesTraiteur } from "../../application/cas-utilisation/useTraiteur";
import type { ReferencesTraiteur } from "../../domaine/modele/Traiteur";
import { enVigueur } from "../../domaine/regle/traiteur";
import { FormulaireDemande } from "../composant/FormulaireDemande";

/** Chemin de « Mes demandes », où la confirmation d'envoi est annoncée. */
export const CHEMIN_MES_DEMANDES = "/resident/traiteur";

function Formulaire({ references }: { readonly references: ReferencesTraiteur }) {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const depot = useDeposerDemande();
  if (enVigueur(references.typesTraiteur).length === 0) return <p>{t("traiteur.demande.aucunType")}</p>;
  if (references.sites.length === 0) return <p>{t("traiteur.demande.aucunSite")}</p>;
  return (
    <>
      {depot.isError && <AlerteErreur erreur={depot.error} />}
      <FormulaireDemande references={references} erreur={depot.error} libelle={t("traiteur.demande.titre")}
        libelleEnvoi={t("traiteur.demande.envoyer")} enCours={depot.isPending}
        onSoumettre={(saisie) => {
          depot.mutate(saisie, { onSuccess: () => { void navigate(CHEMIN_MES_DEMANDES, { state: { demandeEnvoyee: true } }); } });
        }}>
        <Link to={CHEMIN_MES_DEMANDES} className="lien-commande">{t("traiteur.demande.annulerSaisie")}</Link>
      </FormulaireDemande>
    </>
  );
}

/** « Nouvelle demande » de l'espace résident (maquette 20, téléphone) : une colonne, délai minimal du tenant en aide. */
export function PageNouvelleDemande() {
  const { t } = useTranslation();
  const references = useReferencesTraiteur();
  return (
    <main className="espace-resident">
      <h1>{t("traiteur.demande.titre")}</h1>
      <p>{t("traiteur.sousTitre")}</p>
      {references.isPending && <p role="status">{t("commun.chargement")}</p>}
      {references.isError && <AlerteErreur erreur={references.error} />}
      {references.isSuccess && <Formulaire references={references.data} />}
    </main>
  );
}
