# Mini-projet noté : retraits chez un agent

**Poids : 50 % de la note finale** · à rendre après la séance 4 · travail individuel

Rendu : dans le zip du TP4, dossier `mini-projet/` (voir `README.md`), choix **TP4** dans le formulaire. Le projet complet reste dans `madapay/`. La vidéo est déposée sur Google Drive ou YouTube (non répertoriée) et son lien est écrit dans `mini-projet/VIDEO.txt`.

## Contexte

Un client retire de l'argent chez un agent MadaPay. L'API génère un **code de retrait à usage unique** ; l'agent saisit ce code pour valider le retrait et remettre les espèces.

## Travail demandé

1. **Compléter `openapi.yaml`** avec les routes de retrait, leurs schémas et leurs erreurs. Le fichier doit rester valide (Swagger Editor ou `openapi-spec-validator`).
2. **Implémenter** les routes dans votre stack. Vous choisissez les URI, les verbes et les codes de statut, en respectant les conventions du cours (ressource nommée, pas de verbe dans l'URI).
3. **Écrire au moins trois tests** de votre cru sur les retraits (en plus de la suite fournie).
4. **Tourner une démo vidéo de 3 minutes**.

## Règles minimales

- Un `CLIENT` crée un retrait depuis **son** compte ; le montant et les frais sont débités à la création (mêmes règles de frais et de plafond que les transferts).
- Le code est **à usage unique** et **expire** après un délai que vous choisissez et documentez dans le contrat.
- Seul un `AGENT` (ou un `ADMIN`) valide un retrait avec le code.
- Erreurs à prévoir : code inconnu, code expiré, code déjà utilisé, solde insuffisant, plafond dépassé, droits insuffisants. Choisissez le statut et le `code` d'erreur de chacune, et justifiez le choix dans la vidéo.
- Un retrait non validé et expiré rembourse le compte.

## Livrables

| Livrable | Critère de réussite |
|---|---|
| `openapi.yaml` mis à jour | Valide, routes et erreurs documentées, exemples fournis |
| Projet rendu | `docker compose up` fonctionne, suite fournie au vert, trois tests personnels |
| `JOURNAL-IA.md` | Invite, résultat, modifications, pour chaque usage de l'IA |
| Démo vidéo (3 min) | Scénario complet exécuté, puis une route et un choix de conception expliqués |

## Grille d'évaluation (20 points)

| Critère | Points |
|---|---:|
| Contrat OpenAPI cohérent avec l'implémentation | 4 |
| Respect des conventions REST (URI, verbes, statuts, erreurs) | 4 |
| Règles métier (usage unique, expiration, droits, remboursement) | 4 |
| Tests (suite fournie au vert, tests personnels pertinents) | 3 |
| Démo vidéo : clarté et justification d'un choix | 3 |
| Qualité du projet rendu et du journal de bord IA | 2 |

Une explication incohérente avec le code rendu lors de la démo réduit la note du critère concerné.
