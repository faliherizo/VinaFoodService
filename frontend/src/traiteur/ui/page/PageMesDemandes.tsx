import { useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useLocation } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useMesDemandes, useReferencesTraiteur, useRetirerAvis } from "../../application/cas-utilisation/useTraiteur";
import type { MaDemande, ReferencesTraiteur } from "../../domaine/modele/Traiteur";
import { libelleReference } from "../../domaine/regle/traiteur";
import { CarteDemande } from "../composant/CarteDemande";
import { ModaleAnnulerDemande } from "../modale/ModaleAnnulerDemande";
import { ModaleModifierDemande } from "../modale/ModaleModifierDemande";

/** Chemin du formulaire de nouvelle demande. */
export const CHEMIN_NOUVELLE_DEMANDE = "/resident/traiteur/nouvelle";

type Action = { readonly nature: "modifier" | "annuler"; readonly demande: MaDemande } | null;

/** La confirmation d'envoi vient de l'état de navigation posé par le formulaire. */
function estDemandeEnvoyee(etat: unknown): boolean {
  return typeof etat === "object" && etat !== null && "demandeEnvoyee" in etat;
}

/** Modale de l'action choisie sur une carte : modification ou annulation confirmée. */
function ActionSurDemande({ action, references, onFermer, onAnnulee }: { readonly action: Action;
  readonly references: ReferencesTraiteur; readonly onFermer: () => void; readonly onAnnulee: (objet: string) => void }) {
  const { t, i18n } = useTranslation();
  if (action === null) return null;
  if (action.nature === "modifier") return <ModaleModifierDemande demande={action.demande} references={references} onFermer={onFermer} />;
  const objet = t("traiteur.carte.objet", { personnes: action.demande.personnes,
    type: libelleReference(references.typesTraiteur, action.demande.typeTraiteurId, i18n.language) });
  return <ModaleAnnulerDemande demandeId={action.demande.id} objet={objet} onFermer={onFermer} onAnnulee={() => { onAnnulee(objet); }} />;
}

function ListeDemandes({ references }: { readonly references: ReferencesTraiteur }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const [action, setAction] = useState<Action>(null);
  const [annonce, setAnnonce] = useState("");
  const origine = useRef<HTMLElement | null>(null);
  const demandes = useMesDemandes(page);
  const retrait = useRetirerAvis();
  useEffect(() => {
    if (action === null) origine.current?.focus();
  }, [action]);
  const ouvrir = (nature: "modifier" | "annuler") => (demande: MaDemande, commande: HTMLElement) => {
    origine.current = commande;
    setAction({ nature, demande });
  };
  if (demandes.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (demandes.isError) return <AlerteErreur erreur={demandes.error} />;
  return (
    <>
      <p role="status">{annonce}</p>
      {retrait.isError && <AlerteErreur erreur={retrait.error} />}
      {demandes.data.elements.length === 0 ? <p>{t("traiteur.mesDemandes.aucune")}</p> : (
        <ul className="cartes-demandes">
          {demandes.data.elements.map((demande) => (
            <li key={demande.id}>
              <CarteDemande demande={demande} typesTraiteur={references.typesTraiteur} onModifier={ouvrir("modifier")}
                onAnnuler={ouvrir("annuler")} retraitEnCours={retrait.isPending} onRetirerAvis={(retiree) => {
                  retrait.mutate(retiree.id, { onSuccess: () => { setAnnonce(t("traiteur.avis.retire")); } });
                }} />
            </li>
          ))}
        </ul>
      )}
      <Pagination page={demandes.data.page} totalPages={demandes.data.totalPages} onChanger={setPage} />
      <ActionSurDemande action={action} references={references} onFermer={() => { setAction(null); }}
        onAnnulee={(objet) => { setAnnonce(t("traiteur.annulation.annoncee", { objet })); setAction(null); }} />
    </>
  );
}

/** « Mes demandes » de l'espace résident (maquette 20, téléphone) : ses demandes seulement, état et motif écrits, paginées. */
export function PageMesDemandes() {
  const { t } = useTranslation();
  const references = useReferencesTraiteur();
  const location = useLocation();
  return (
    <main className="espace-resident">
      <h1>{t("traiteur.mesDemandes.titre")}</h1>
      <p>{t("traiteur.sousTitre")}</p>
      {estDemandeEnvoyee(location.state) && <p role="status" className="confirmation">{t("traiteur.demande.envoyee")}</p>}
      <p><Link to={CHEMIN_NOUVELLE_DEMANDE} className="lien-commande principal">{t("traiteur.mesDemandes.nouvelle")}</Link></p>
      {references.isPending && <p role="status">{t("commun.chargement")}</p>}
      {references.isError && <AlerteErreur erreur={references.error} />}
      {references.isSuccess && <ListeDemandes references={references.data} />}
    </main>
  );
}
