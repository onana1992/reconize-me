# Guide — Domaine et sous-domaines Recogniz-Me

**Plateforme :** Recogniz-Me  
**Version :** 1.1  
**Date :** 22 décembre 2026  
**Statut :** domaine acheté, URL de production figées  
**Hébergement :** Render, déjà décrit dans [`guide-render.md`](./guide-render.md)

Le domaine de production est **`recogniz-me.com`**. Chaque application web est un sous-domaine de ce nom. Les URL `*.onrender.com` restent les cibles DNS ; le public voit les noms ci-dessous.

**Fichiers liés :**

- [`guide-render.md`](./guide-render.md) — services Render, variables, déploiement
- [`render.yaml`](../../render.yaml) — URL publiques de production
- [`.github/workflows/ci-cd.yml`](../../.github/workflows/ci-cd.yml) — URL figées au build Next.js

---

## 1. Découpage en production

| Application | Dossier | URL publique | Cible DNS Render |
|---|---|---|---|
| Vitrine | `web/site` | `https://recogniz-me.com` et `https://www.recogniz-me.com` | `recogniz-me-site.onrender.com` |
| Console client | `web/console` | `https://console.recogniz-me.com` | `recogniz-me-console.onrender.com` |
| Parcours de capture | `web/flow` | `https://flow.recogniz-me.com` | `recogniz-me-flow.onrender.com` |
| API | `api` | `https://api.recogniz-me.com` | `recogniz-me-api.onrender.com` |
| Administration | `web/admin` | `https://admin.recogniz-me.com`, plus tard | service admin, une fois déployé |

`test-app` est un banc marchand local. Il n’a pas besoin d’un sous-domaine public. Ses appels par défaut visent `https://api.recogniz-me.com`.

Si un nom de service Render a été suffixé au premier déploiement, reprendre les vraies URL `https://….onrender.com` affichées dans le dashboard. Les CNAME de la section 4 suivent ces URL réelles.

---

## 2. Domaine

Le domaine `recogniz-me.com` est déjà acheté. Les sous-domaines (`console`, `flow`, `api`, `www`) se créent dans le DNS, sans achat supplémentaire.

Garder le renouvellement automatique et la protection WHOIS. Le DNS peut rester chez le registrar, ou passer chez Cloudflare.

---

## 3. Relier chaque service Render

Chaque service a déjà une URL `*.onrender.com`. Le domaine personnalisé se pose par-dessus, sans recréer les services.

Pour chaque application :

1. Render → le service → **Settings** → **Custom Domains** → **Add Custom Domain**.
2. Saisir le nom, par exemple `console.recogniz-me.com`.
3. Chez le registrar, créer l’enregistrement DNS de la section 4.
4. Revenir dans Render et cliquer **Verify**.
5. Attendre le certificat HTTPS. Render le crée et le renouvelle tout seul. Tout le trafic HTTP est redirigé vers HTTPS.

| Service Render | Domaine à ajouter |
|---|---|
| `recogniz-me-site` | `recogniz-me.com` |
| `recogniz-me-console` | `console.recogniz-me.com` |
| `recogniz-me-flow` | `flow.recogniz-me.com` |
| `recogniz-me-api` | `api.recogniz-me.com` |

Si l’on ajoute la racine `recogniz-me.com`, Render ajoute aussi `www.recogniz-me.com` et le redirige vers la racine. Si l’on ajoute `www` en premier, Render ajoute la racine et la redirige vers `www`. Un seul des deux suffit dans le dashboard ; les deux enregistrements DNS restent nécessaires.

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

### Racine `recogniz-me.com`

Si le registrar accepte un `ALIAS` / `ANAME` (ou un CNAME aplati) à la racine, pointer `@` vers `recogniz-me-site.onrender.com`.

Sinon, créer un enregistrement **A** :

| Nom DNS | Type | Cible |
|---|---|---|
| `@` | A | `216.24.57.1` |

`216.24.57.1` est l’adresse IPv4 du répartiteur de charge Render. Elle sert uniquement à la racine, quand le registrar refuse un CNAME sur `@`. Render lit ensuite le nom demandé et envoie le trafic vers le service. Les sous-domaines n’utilisent pas cette IP.

Chez Cloudflare, utiliser un CNAME même pour la racine (`@` → `recogniz-me-site.onrender.com`), et laisser le proxy en **DNS only** (nuage gris) jusqu’à ce que Render indique que le certificat est émis. Ensuite seulement, le proxy peut passer en **Proxied**. Mode SSL/TLS : **Full**.

La propagation DNS prend en général quelques minutes, parfois plus. Si **Verify** échoue, attendre puis réessayer. Après l’ajout du domaine, le dashboard Render affiche les enregistrements exacts : cette valeur-là fait foi.

---

## 5. Coût Render des domaines personnalisés

Sur le plan Hobby, Render inclut **2** domaines personnalisés. Chaque domaine en plus coûte **0,25 $/mois**. Le plan Pro en inclut 15.

Avec la racine, `www`, `console`, `flow` et `api`, le compte arrive à environ 5 domaines. `www` ajouté automatiquement par Render compte aussi.

---

## 6. URL de l’application

Le DNS fait arriver le navigateur au bon service. L’application écrit les URL publiques via les variables ci-dessous. Elles sont déjà dans [`render.yaml`](../../render.yaml) et dans le workflow CI.

Next.js fige `API_BASE_URL` et `NEXT_PUBLIC_*` **au build**. Après modification, redéployer les fronts. L’API lit ses variables au démarrage ; un redéploiement suffit.

Le Blueprint dans git ne change pas tout seul les variables déjà saisies dans le dashboard Render. Les aligner là-bas, puis redéployer.

### API

| Variable | Valeur |
|---|---|
| `KYC_PUBLIC_API_BASE_URL` | `https://api.recogniz-me.com` |
| `KYC_PUBLIC_CONSOLE_BASE_URL` | `https://console.recogniz-me.com` |
| `KYC_PUBLIC_FLOW_BASE_URL` | `https://flow.recogniz-me.com` |
| `KYC_CORS_ALLOWED_ORIGIN_PATTERNS` | `https://console.recogniz-me.com,https://flow.recogniz-me.com,https://recogniz-me.com,https://www.recogniz-me.com` |
| `KYC_SESSION_COOKIE_SECURE` | `true` |

Les e-mails de vérification, de réinitialisation et d’invitation utilisent `KYC_PUBLIC_CONSOLE_BASE_URL`. Les liens de parcours hébergé utilisent `KYC_PUBLIC_FLOW_BASE_URL`. Les URL d’upload signées utilisent `KYC_PUBLIC_API_BASE_URL`. Le logo des e-mails est servi par la vitrine : `https://recogniz-me.com/email/logo-40.png`.

### Console et flow

| Service | Variable | Valeur |
|---|---|---|
| Console | `API_BASE_URL` | `https://api.recogniz-me.com` |
| Flow | `API_BASE_URL` | `https://api.recogniz-me.com` |
| Console | `NEXT_PUBLIC_SITE_URL` | `https://recogniz-me.com` |

La console et le flow appellent l’API **côté serveur**. Le cookie `rm_session` reste sur `console.recogniz-me.com`. Il n’y a pas besoin de cookie partagé sur `.recogniz-me.com`.

Les extraits d’installation de la console copient `https://api.recogniz-me.com`. Le plugin client se charge depuis `https://api.recogniz-me.com/v1/plugin.js`.

### Site

| Variable | Valeur |
|---|---|
| `NEXT_PUBLIC_SITE_URL` | `https://recogniz-me.com` |
| `NEXT_PUBLIC_CONSOLE_URL` | `https://console.recogniz-me.com` |
| `NEXT_PUBLIC_API_URL` | `https://api.recogniz-me.com` |
| `NEXT_PUBLIC_SITE_INDEXABLE` | `false` tant que le domaine n’est pas le domaine définitif en ligne ; `true` ensuite |
| `NEXT_PUBLIC_CONTACT_EMAIL` | `contact@recogniz-me.com` |
| `NEXT_PUBLIC_PRIVACY_EMAIL` | `privacy@recogniz-me.com` |

### Stripe

Le endpoint webhook de production est :

```text
https://api.recogniz-me.com/v1/webhooks/stripe
```

Reprendre le `whsec_…` dans `STRIPE_WEBHOOK_SECRET` si Stripe en émet un nouveau.

---

## 7. Ordre d’exécution

1. Ajouter chaque domaine personnalisé dans Render.
2. Créer les enregistrements DNS, sans AAAA.
3. Vérifier chaque domaine dans Render et attendre le certificat.
4. Aligner les variables de la section 6 dans le dashboard Render.
5. Redéployer l’API, la console, le flow et le site.
6. Mettre à jour le webhook Stripe.
7. Vérifier le parcours de la section 8.

Garder les URL `*.onrender.com` actives jusqu’à ce que les nouveaux noms répondent. Les anciens liens déjà envoyés par e-mail ou déjà copiés par un client cesseront de fonctionner seulement après désactivation du sous-domaine Render, ou après changement des bases publiques.

---

## 8. Vérifier

1. `https://recogniz-me.com` ouvre la vitrine. `https://www.recogniz-me.com` redirige vers la racine, ou l’inverse selon le choix Render.
2. `https://console.recogniz-me.com` ouvre la connexion. Un compte existant peut se connecter.
3. Un e-mail de vérification ou de réinitialisation pointe vers `https://console.recogniz-me.com/…`.
4. Un parcours hébergé s’ouvre sur `https://flow.recogniz-me.com/flow/…` et joint l’API.
5. `GET https://api.recogniz-me.com/actuator/health` renvoie `{"status":"UP"}`.
6. `https://recogniz-me.com/email/logo-40.png` affiche le sceau de la marque.
7. Le cadenas HTTPS est présent sur chaque nom.
8. Un paiement sandbox revient sur `https://console.recogniz-me.com/settings/billing`.
9. Dans la console, un extrait d’installation affiche `https://api.recogniz-me.com`.

---

## 9. Dépannage

| Symptôme | Cause probable |
|---|---|
| Render refuse de vérifier le domaine | CNAME ou A incorrect, AAAA encore présent, ou DNS pas encore propagé. |
| Certificat bloqué derrière Cloudflare | Proxy orange trop tôt. Repasser en DNS only jusqu’à l’émission. |
| La vitrine s’ouvre, la console appelle encore `onrender.com` | `API_BASE_URL` n’était pas défini au build. Corriger, puis redéployer la console et le flow. |
| CORS refusé | `KYC_CORS_ALLOWED_ORIGIN_PATTERNS` ne contient pas la nouvelle origine HTTPS, sans slash final. |
| E-mail avec un lien `onrender.com` | `KYC_PUBLIC_CONSOLE_BASE_URL` ou `KYC_PUBLIC_FLOW_BASE_URL` pas encore mis à jour, ou API pas redéployée. |
| Logo d’e-mail cassé | La vitrine n’a pas encore été redéployée avec `web/site/public/email/logo-40.png`. |
| Webhook Stripe en échec | Endpoint encore sur l’ancienne URL, ou `STRIPE_WEBHOOK_SECRET` obsolète. |
| `502` juste après Verify | Render met encore à jour le routage. Attendre quelques minutes. |

---

## 10. Plus tard : administration

Quand `web/admin` sera déployé sur Render :

1. Créer le service, par exemple `recogniz-me-admin`.
2. Ajouter le domaine `admin.recogniz-me.com`.
3. CNAME `admin` → l’URL `onrender.com` de ce service.
4. Pointer `kyc.admin.public-base-url` vers `https://admin.recogniz-me.com`, pour les invitations staff.
5. Ajouter cette origine à CORS si l’admin appelle l’API depuis le navigateur.
