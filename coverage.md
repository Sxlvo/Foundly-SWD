# Lab 4 · Code Coverage con JaCoCo

## Configurazione

In `pom.xml` abbiamo aggiornato `jacoco-maven-plugin` alla versione **`0.8.16`** con tre esecuzioni:
- `prepare-agent` per strumentare il bytecode durante i test Surefire;
- `report` (fase `test`) per generare `target/site/jacoco/index.html` e `jacoco.xml`;
- `check` (fase `verify`) con regole applicate per **`PACKAGE`**: **`80%` righe (`LINE`)**, **`75%` rami (`BRANCH`)** e **`100%` classi (`CLASS`)**.

## Analisi prima e dopo i nuovi test

Alla prima esecuzione di `./mvnw clean verify` il controllo `jacoco:check` ha bloccato la build con **8 violazioni**:
- globale iniziale: **`81.0%` righe** (`1670/2061`), **`61.5%` rami** (`486/790`), **`43/46` classi**;
- `controller`: `85%` classi (mancavano `DropPointServlet`, `IndexServlet`, `SearchServlet`) e `67.7%` rami;
- `model.service`: `65.3%` righe e `43.8%` rami (scoperti `aggiornaProfilo`, `resetPasswordByEmail`, `cancellaUtente` e vari rami di `DropPointService` ed `EmailService`);
- `model.dao`: `77.9%` righe e `56.8%` rami (scoperti `doRetrieveByStato`, `doUpdateProfilo`, `setDataRitiroIfNull` e i rami `SQLException` / `0` righe aggiornate);
- `model` (`ConPool`): `21.4%` righe e `0%` rami.

Per isolare senza rete né variabili d'ambiente reali `ConPool` ed `EmailService`, abbiamo aggiunto due overload package-private (`ConPool.getConnection(Function)` ed `EmailService(Consumer<Runnable>)`), mantenendo invariati i costruttori/metodi pubblici usati in produzione. Aggiungendo `ConPoolTest`, i 3 test servlet mancanti e i casi scoperti su service, DAO e controller (totale **195 test**), `clean verify` supera tutte le soglie:

| Package | Classi | Righe | Rami |
| :--- | :---: | :---: | :---: |
| `controller` | `20/20` (100%) | `98.1%` | `81.4%` |
| `model.service` | `5/5` (100%) | `99.2%` | `88.5%` |
| `model.dao` | `4/4` (100%) | `100.0%` | `77.9%` |
| `model.utils` | `2/2` (100%) | `88.9%` | `100.0%` |
| `model` | `1/1` (100%) | `81.2%` | `100.0%` |
| `model.bean` / `enums` | `14/14` (100%) | `100.0%` | — |
| **Totale progetto** | **`46/46` (100%)** | **`98.7%`** | **`81.7%`** |

## Piano di miglioramento

Le poche righe/rami ancora scoperti riguardano rami difensivi secondari in `AreaDropPointServlet`, `ProfiloDropPointServlet`, `DettaglioSegnalazioneServlet` e il blocco `ClassNotFoundException` del driver JDBC in `ConPool`. Nei prossimi interventi prevediamo di coprire i casi limite sui parametri opzionali delle servlet Drop-Point e monitorare eventuali cali su PR tramite Codecov.
