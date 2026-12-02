# Lab 4 · Code Coverage con JaCoCo

## Configurazione

In `pom.xml` abbiamo aggiornato JaCoCo alla versione **0.8.16**. `prepare-agent` raccoglie i dati durante i test e `report` genera i report HTML e XML. Durante `verify`, `check` blocca la build se un package scende sotto l’**80% delle righe, il 75% dei rami o il 100% delle classi**.

## Scelta dei test e risultati

Partivamo già da **186 test**, con l’**81,0% delle righe** e il **61,5% dei rami** coperti. La prima build si è fermata con **8 violazioni** perché le soglie valgono per ogni package. Le lacune più importanti erano nei servizi, nell’accesso ai dati e in tre servlet senza test dedicati.

Con il tempo disponibile abbiamo preferito le classi che prendono decisioni o scrivono dati. Un errore nel servizio di recupero password può impedire l’accesso all’utente. Un DAO che segnala successo quando il database ha aggiornato zero righe può far credere che una modifica sia stata salvata. Abbiamo incluso le servlet scoperte perché gestiscono richieste che arrivano dal sito. I modelli che contengono soprattutto dati erano già raggiunti dai test e aggiungere altri controlli sui getter avrebbe coperto meno comportamenti utili. I mock ci hanno permesso di riprodurre gli errori senza avviare MySQL o inviare email.

Il numero alto dipende dalla copertura di partenza e da quanti esiti verifica la suite finale. Un solo test sul recupero password, per esempio, esercita tre percorsi del codice con un’email assente, un aggiornamento riuscito e uno fallito. Abbiamo ampliato anche i test esistenti, quindi il totale di **195 test** racconta solo una parte del lavoro. La copertura dei rami nei servizi è passata dal **43,8% all’88,5%** e nei DAO dal **56,8% al 77,9%**. La tabella riporta i risultati finali di `clean verify`.

| Package | Classi | Righe | Rami |
| :--- | :---: | :---: | :---: |
| `controller` | `20/20` (100%) | `98.1%` | `81.4%` |
| `model.service` | `5/5` (100%) | `99.2%` | `88.5%` |
| `model.dao` | `4/4` (100%) | `100.0%` | `77.9%` |
| `model.utils` | `2/2` (100%) | `88.9%` | `100.0%` |
| `model` | `1/1` (100%) | `81.2%` | `100.0%` |
| `model.bean` / `enums` | `14/14` (100%) | `100.0%` | — |
| **Totale progetto** | **`46/46` (100%)** | **`98.7%`** | **`81.7%`** |

Su Codecov lo stesso report vale **93,41%** perché le righe parzialmente coperte sono conteggiate come mancate. Lo zero precedente nel grafico era legato al caricamento del report. [Report Codecov](https://app.codecov.io/github/sxlvo/foundly-swd/commit/8f2da384ea504636c822ce1eb1f8d1cb34103fd4)

## Dove ci siamo fermati

Ci siamo fermati dopo aver verificato i flussi principali e superato le soglie in ogni package. Restano alcuni casi meno frequenti, come certi parametri opzionali dei Drop-Point e l’assenza del driver JDBC. Con più tempo partiremmo dai parametri opzionali, perché possono cambiare il risultato visibile all’utente. Le prove con MySQL e posta reali richiedono un ambiente di integrazione dedicato.
