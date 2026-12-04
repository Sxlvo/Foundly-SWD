# Lab 7 · Analisi di sicurezza integrata in GitHub

Abbiamo integrato in Foundly gli strumenti nativi di sicurezza di GitHub: **Code Scanning con CodeQL**, **Secret Scanning** e **Dependabot**, per rilevare vulnerabilità nel codice, segreti esposti e dipendenze vulnerabili prima che arrivino su `main`.

## 1. Configurazione di Code Scanning (CodeQL)

Il workflow [`.github/workflows/codeql-analysis.yml`](.github/workflows/codeql-analysis.yml) analizza il codice **Java 21** a ogni `push` e `pull_request` su `main`/`master` e ogni settimana. Usa `github/codeql-action@v4` con permessi minimi (`contents: read`, `actions: read`, `security-events: write`), compila il progetto con `./mvnw clean compile` ed esegue la suite **`security-and-quality`** per controllare sia vulnerabilità (SQL injection, XSS, ReDoS, TLS, risorse non chiuse) sia difetti del codice (null dereference, assegnazioni morte).

## 2. Configurazione di Secret Scanning

Nel repository pubblico `Sxlvo/Foundly-SWD`, **Secret Scanning** e **Push Protection** controllano la cronologia e bloccano i push che contengono chiavi o token noti. In Foundly nessuna credenziale è cablata nei sorgenti:
- `ConPool` legge `DB_URL`, `DB_USER` e `DB_PASSKEY` solo da variabili d’ambiente;
- `EmailService` legge `SMTP_PASSKEY` dall’ambiente;
- Docker Compose usa Docker Secrets da `.local-secrets/` (esclusa in `.gitignore` e `.dockerignore`), mentre GitHub Actions conserva i token nei segreti cifrati del repository. Il file `db/aiven-ca.pem` è il certificato pubblico della CA del database.

## 3. Configurazione di Dependabot

Il file [`.github/dependabot.yml`](.github/dependabot.yml) controlla due ecosistemi:
- **Maven (`/`):** scansione **giornaliera** (`daily`) del `pom.xml`, massimo 10 PR aperte, prefisso `deps:` e revisione assegnata a `Sxlvo`;
- **GitHub Actions (`/`):** scansione **settimanale** (`weekly`) delle action usate nei workflow, massimo 5 PR aperte e prefisso `ci:`.

## 4. Integrazione nella pipeline CI/CD e Quality Gate

In [`.github/workflows/ci.yml`](.github/workflows/ci.yml) il job **`security`** parte dopo `build-and-test` (`needs: build-and-test`). Superati i 199 test JUnit, le soglie JaCoCo (80% righe, 75% rami, 100% classi) e PITest (80% mutation score), il job esegue CodeQL e interroga le API GitHub per verificare che gli alert Dependabot aperti siano zero, facendo fallire la build in presenza di vulnerabilità. Il workflow Docker pubblica l’immagine solo se l’intera `Foundly CI` ha successo.

## 5. Security Policy e interventi applicati

- **Priorità e rimedio.** Gli alert *Critical* e *High* bloccano il rilascio e vengono risolti subito; quelli *Medium* e *Low* entro la prima iterazione utile. Nel Lab 7 abbiamo corretto preventivamente:
  1. *Dipendenze Maven:* aggiornato `mysql-connector-j` da `9.2.0` a `26.10.0` (CVE-2025-30706), `jakarta.mail` da `2.0.1` a `2.0.2` (CVE-2025-7962), `org.json:json` da `20231013` a `20260814` (CVE-2026-59171) e rimosso `tomcat-jdbc:11.0.4` inutilizzato.
  2. *Immagini e XSS:* introdotta l’allowlist MIME (`ImageContentTypes`: JPEG, PNG, WebP, GIF) in upload ed erogazione con header `X-Content-Type-Options: nosniff`.
  3. *Input, SMTP, sessioni e accessi:* resa lineare la regex email (anti-ReDoS) e limitata la password a 72 caratteri; abilitati `mail.smtp.ssl.checkserveridentity=true` ed escaping HTML in `EmailService`; aggiunti `changeSessionId()` al login, cookie `HttpOnly` in `web.xml`, confronto in tempo costante e massimo 5 tentativi per il codice OTP, timeout e `try-with-resources` in `GeocodingUtils` e controlli di proprietà (anti-IDOR) in `GestioneReclamoServlet`.
- **PR Dependabot e segreti.** Ogni PR di Dependabot deve superare `Foundly CI` prima del merge. Se una chiave viene esposta, viene subito revocata e ruotata sul servizio esterno (Aiven, Gmail, Docker Hub, Codecov) e aggiornata nei segreti d’ambiente.

## 6. Metriche di sicurezza

| Metrica | Prima del Lab 7 | Stato finale su `main` |
| --- | ---: | ---: |
| Alert CodeQL (*High / Medium / Low*) | 0 (non attivo) | **0 / 0 / 0** |
| Alert Secret Scanning aperti | 0 | **0** |
| Dipendenze con CVE note (*High / Medium*) | 2 High, 1 Medium | **0 / 0** (0 alert Dependabot) |
| Tempo di rimedio (MTTR) nel Lab 7 | — | **< 1 giorno** (risolti prima del merge) |
