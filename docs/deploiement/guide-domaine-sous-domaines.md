# Guide — Acheter un domaine et lier chaque application à un sous-domaine

**Plateforme :** Recogniz-Me  
**Version :** 1.0  
**Date :** 22 décembre 2026  
**Statut :** prêt à appliquer  
**Hébergement :** Render, déjà décrit dans [`guide-render.md`](./guide-render.md)

Ce guide achète **un seul domaine**, puis attache chaque application web déjà en ligne à un sous-domaine de ce domaine. Les sous-domaines sont gratuits une fois le domaine acheté. Le DNS seul ne suffit pas : les URL publiques de l’API et des fronts doivent aussi être mises à jour, puis les services redéployés.

**Fichiers liés :**

- [`guide-render.md`](./guide-render.md) — services Render, variables, déploiement
- [`render.yaml`](../../render.yaml) — URL actuelles `*.onrender.com`
- [`.github/workflows/ci-cd.yml`](../../.github/workflows/ci-cd.yml) — URL figées au build Next.js

---

## 1. Découpage proposé

Les textes juridiques et les e-mails du produit utilisent déjà `recogniz.me`. Au 22 décembre 2026, ce nom n’apparaissait pas enregistré. Vérifier la disponibilité au moment de l’achat. Si le nom est pris, remplacer `recogniz.me` partout dans ce guide par le domaine réellement acheté.

| Application | Dossier | URL Render actuelle | Sous-domaine proposé |
|---|---|---|---|
| Vitrine | `web/site` | `https://recogniz-me-site.onrender.com` | `https://recogniz.me` et `https://www.recogniz.me` |
| Console client | `web/console` | `https://recogniz-me-console.onrender.com` | `https://console.recogniz.me` |
| Parcours de capture | `web/flow` | `https://recogniz-me-flow.onrender.com` | `https://flow.recogniz.me` |
| API | `api` | `https://recogniz-me-api.onrender.com` | `https://api.recogniz.me` |
| Administration | `web/admin` | pas encore sur Render | `https://admin.recogniz.me`, plus tard |

`test-app` est un banc marchand local. Il n’a pas besoin d’un sous-domaine public.

Si un nom de service Render a été suffixé au premier déploiement, reprendre les vraies URL `https://….onrender.com` affichées dans le dashboard. Les cibles DNS de la section 4 suivent ces URL réelles.

---

## 2. Acheter le domaine

1. Créer un compte chez un registrar : Cloudflare, Porkbun ou Namecheap.
2. Chercher `recogniz.me`, ou un autre nom si celui-ci est pris.
3. Activer le renouvellement automatique et la protection WHOIS.
4. Garder le DNS chez ce registrar, ou pointer les nameservers vers Cloudflare.

Un `.me` coûte en général quelques dizaines de dollars par an. Les sous-domaines (`console`, `flow`, `api`, `www`) se créent ensuite dans le DNS, sans achat supplémentaire.

---

## 3. Relier chaque service Render

Chaque service a déjà une URL `*.onrender.com`. Le domaine personnalisé se pose par-dessus, sans recréer les services.

Pour chaque application :

1. Render → le service → **Settings** → **Custom Domains** → **Add Custom Domain**.
2. Saisir le nom, par exemple `console.recogniz.me`.
3. Chez le registrar, créer l’enregistrement DNS de la section 4.
4. Revenir dans Render et cliquer **Verify**.
5. Attendre le certificat HTTPS. Render le crée et le renouvelle tout seul. Tout le trafic HTTP est redirigé vers HTTPS.

Répéter pour :

| Service Render | Domaine à ajouter |
|---|---|
| `recogniz-me-site` | `recogniz.me` |
| `recogniz-me-console` | `console.recogniz.me` |
| `recogniz-me-flow` | `flow.recogniz.me` |
| `recogniz-me-api` | `api.recogniz.me` |

Si l’on ajoute la racine `recogniz.me`, Render ajoute aussi `www.recogniz.me` et le redirige vers la racine. Si l’on ajoute `www` en premier, Render ajoute la racine et la redirige vers `www`. Un seul des deux suffit dans le dashboard ; les deux enregistrements DNS restent nécessaires.

Les URL `*.onrender.com` continuent de répondre tant qu’elles ne sont pas désactivées dans **Settings → Custom Domains**.

---

## 4. Enregistrements DNS

Supprimer tout enregistrement **AAAA**. Render n’utilise pas IPv6 ; un AAAA peut empêcher la vérification ou le certificat.

### Sous-domaines

Toujours un **CNAME** vers l’URL Render du service :

| Nom DNS | Type | Cible |
|---|---|---|
| `www` | CNAME | `recogniz-me-site.onrender.com` |
| `console` | CNAME | `recogniz-me-console.onrender.com` |
| `flow` | CNAME | `recogniz-me-flow.onrender.com` |
| `api` | CNAME | `recogniz-me-api.onrender.com` |

### Racine `recogniz.me`

Si le registrar accepte un `ALIAS` / `ANAME` (ou un CNAME aplati) à la racine, pointer `@` vers `recogniz-me-site.onrender.com`.

Sinon, créer un enregistrement **A** :

| Nom DNS | Type | Cible |
|---|---|---|
| `@` | A | `216.24.57.1` |

Chez Cloudflare, utiliser un CNAME même pour la racine (`@` → `recogniz-me-site.onrender.com`), et laisser le proxy en **DNS only** (nuage gris) jusqu’à ce que Render indique que le certificat est émis. Ensuite seulement, le proxy peut passer en **Proxied**. Mode SSL/TLS : **Full**.

La propagation DNS prend en général quelques minutes, parfois plus. Si **Verify** échoue, attendre puis réessayer.

---

## 5. Coût Render des domaines personnalisés

Sur le plan Hobby, Render inclut **2** domaines personnalisés. Chaque domaine en plus coûte **0,25 $/mois**. Le plan Pro en inclut 15.

Avec la racine, `www`, `console`, `flow` et `api`, le compte arrive à environ 5 domaines. `www` ajouté automatiquement par Render compte aussi.

---

## 6. Mettre à jour les URL de l’application

Le DNS fait arriver le navigateur au bon service. L’application, elle, continue d’écrire les anciennes URL tant que les variables ci-dessous n’ont pas changé.

Next.js fige `API_BASE_URL` et `NEXT_PUBLIC_*` **au build**. Après modification, redéployer les fronts. L’API lit ses variables au démarrage ; un redéploiement suffit.

Mettre à jour Render (dashboard ou Blueprint), [`render.yaml`](../../render.yaml), et [`.github/workflows/ci-cd.yml`](../../.github/workflows/ci-cd.yml).

### API

| Variable | Valeur |
|---|---|
| `KYC_PUBLIC_API_BASE_URL` | `https://api.recogniz.me` |
| `KYC_PUBLIC_CONSOLE_BASE_URL` | `https://console.recogniz.me` |
| `KYC_PUBLIC_FLOW_BASE_URL` | `https://flow.recogniz.me` |
| `KYC_CORS_ALLOWED_ORIGIN_PATTERNS` | `https://console.recogniz.me,https://flow.recogniz.me,https://recogniz.me,https://www.recogniz.me` |
| `KYC_SESSION_COOKIE_SECURE` | `true` (déjà le cas en production) |

Les e-mails de vérification, de réinitialisation et d’invitation utilisent `KYC_PUBLIC_CONSOLE_BASE_URL`. Les liens de parcours hébergé utilisent `KYC_PUBLIC_FLOW_BASE_URL`. Les URL d’upload signées utilisent `KYC_PUBLIC_API_BASE_URL`.

### Console et flow

| Service | Variable | Valeur |
|---|---|---|
| Console | `API_BASE_URL` | `https://api.recogniz.me` |
| Flow | `API_BASE_URL` | `https://api.recogniz.me` |
| Console | `NEXT_PUBLIC_SITE_URL` | `https://recogniz.me` |

La console et le flow appellent l’API **côté serveur**. Le cookie `rm_session` reste sur `console.recogniz.me`. Il n’y a pas besoin de cookie partagé sur `.recogniz.me`.

### Site

| Variable | Valeur |
|---|---|
| `NEXT_PUBLIC_SITE_URL` | `https://recogniz.me` |
| `NEXT_PUBLIC_CONSOLE_URL` | `https://console.recogniz.me` |
| `NEXT_PUBLIC_API_URL` | `https://api.recogniz.me` |
| `NEXT_PUBLIC_SITE_INDEXABLE` | `false` tant que le domaine n’est pas le domaine définitif en ligne ; `true` ensuite |

### Stripe

Remplacer le endpoint webhook par :

```text
https://api.recogniz.me/v1/webhooks/stripe
```

Reprendre le nouveau `whsec_…` dans `STRIPE_WEBHOOK_SECRET` si Stripe en émet un.

### Code encore figé sur `onrender.com`

Après le changement de domaine, ces constantes doivent suivre `https://api.recogniz.me` :

- `web/console/lib/api.ts` — `DEPLOYED_API_URL`, extraits d’installation copiés par le client
- `test-app/app/api/verifications/route.ts`
- `test-app/app/api/authentications/route.ts`
- `test-app/app/api/authentications/[id]/route.ts`

---

## 7. Ordre d’exécution

1. Acheter le domaine.
2. Ajouter chaque domaine personnalisé dans Render.
3. Créer les enregistrements DNS, sans AAAA.
4. Vérifier chaque domaine dans Render et attendre le certificat.
5. Mettre à jour les variables de la section 6.
6. Redéployer l’API, la console, le flow et le site.
7. Mettre à jour le webhook Stripe.
8. Vérifier le parcours de la section 8.

Garder les URL `*.onrender.com` actives jusqu’à ce que les nouveaux noms répondent. Les anciens liens déjà envoyés par e-mail ou déjà copiés par un client cesseront de fonctionner seulement après désactivation du sous-domaine Render, ou après changement des bases publiques.

---

## 8. Vérifier

1. `https://recogniz.me` ouvre la vitrine. `https://www.recogniz.me` redirige vers la racine, ou l’inverse selon le choix Render.
2. `https://console.recogniz.me` ouvre la connexion. Un compte existant peut se connecter.
3. Un e-mail de vérification ou de réinitialisation pointe vers `https://console.recogniz.me/…`.
4. Un parcours hébergé s’ouvre sur `https://flow.recogniz.me/flow/…` et joint l’API.
5. `GET https://api.recogniz.me/actuator/health` renvoie `{"status":"UP"}`.
6. Le cadenas HTTPS est présent sur chaque nom.
7. Un paiement sandbox revient sur `https://console.recogniz.me/settings/billing`.
8. Dans la console, un extrait d’installation affiche `https://api.recogniz.me`.

---

## 9. Dépannage

| Symptôme | Cause probable |
|---|---|
| Render refuse de vérifier le domaine | CNAME ou A incorrect, AAAA encore présent, ou DNS pas encore propagé. |
| Certificat bloqué derrière Cloudflare | Proxy orange trop tôt. Repasser en DNS only jusqu’à l’émission. |
| La vitrine s’ouvre, la console appelle encore `onrender.com` | `API_BASE_URL` n’était pas défini au build. Corriger, puis redéployer la console et le flow. |
| CORS refusé | `KYC_CORS_ALLOWED_ORIGIN_PATTERNS` ne contient pas la nouvelle origine HTTPS, sans slash final. |
| E-mail avec un lien `onrender.com` | `KYC_PUBLIC_CONSOLE_BASE_URL` ou `KYC_PUBLIC_FLOW_BASE_URL` pas encore mis à jour, ou API pas redéployée. |
| Webhook Stripe en échec | Endpoint encore sur l’ancienne URL, ou `STRIPE_WEBHOOK_SECRET` obsolète. |
| `502` juste après Verify | Render met encore à jour le routage. Attendre quelques minutes. |

---

## 10. Plus tard : administration

Quand `web/admin` sera déployé sur Render :

1. Créer le service, par exemple `recogniz-me-admin`.
2. Ajouter le domaine `admin.recogniz.me`.
3. CNAME `admin` → l’URL `onrender.com` de ce service.
4. Pointer `kyc.admin.public-base-url` vers `https://admin.recogniz.me`, pour les invitations staff.
5. Ajouter cette origine à CORS si l’admin appelle l’API depuis le navigateur.
