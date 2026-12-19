# Lab 4 · Code coverage con JaCoCo

JaCoCo **0.8.16** avvia la raccolta con `prepare-agent`, genera i report HTML e XML nella fase `test` e controlla ogni package con `check` nella fase `verify`. Le soglie sono **80% delle righe, 75% dei rami e 100% delle classi**.

## Perché abbiamo scelto questi test

Con i **186 test** di partenza coprivamo l’**81,0% delle righe** e il **61,5% dei rami**. Al primo controllo c’erano **8 violazioni**. Abbiamo dato priorità al recupero password, ai DAO e alle servlet senza test dedicati, perché un errore in questi punti può bloccare un utente o dare per salvata una modifica che il database ha rifiutato. Le classi che contengono soprattutto dati erano già raggiunte dai test.

Il risultato finale parte quindi da una suite già ampia. Abbiamo aggiunto test e ampliato quelli esistenti per verificare più esiti. Nel recupero password, per esempio, proviamo un’email assente, un aggiornamento riuscito e uno fallito. Con **195 test**, la copertura dei rami è salita dal **43,8% all’88,5%** nei servizi e dal **56,8% al 77,9%** nei DAO.

| Package | Classi | Righe | Rami |
| --- | ---: | ---: | ---: |
| `controller` | 20/20 | 98,1% | 81,4% |
| `model.service` | 5/5 | 99,2% | 88,5% |
| `model.dao` | 4/4 | 100,0% | 77,9% |
| `model.utils` | 2/2 | 88,9% | 100,0% |
| `model` | 1/1 | 81,2% | 100,0% |
| `model.bean` e `enums` | 14/14 | 100,0% | — |
| **Totale del Lab 4** | **46/46** | **98,7%** | **81,7%** |

Codecov riporta **93,41%** perché nel suo calcolo le righe parzialmente coperte contano come mancate. Lo zero che compariva all’inizio era legato al caricamento del report. [Report Codecov del Lab 4](https://app.codecov.io/github/sxlvo/foundly-swd/commit/8f2da384ea504636c822ce1eb1f8d1cb34103fd4)

Con il tempo disponibile ci siamo fermati dopo aver coperto i flussi principali e superato le soglie. Tra i punti meno coperti c’è `ConPool`, che gestisce le connessioni al database. Restano casi come l’assenza del driver JDBC e alcuni parametri opzionali dei Drop-Point. Daremmo priorità a questi parametri, perché incidono sulla risposta che riceve l’utente.

Nella verifica su `5c4c791` restano fuori dai test il metodo `getCoordinates` che apre la connessione reale e il codice che crea i thread per l’invio delle email. Simuliamo entrambe le operazioni per rendere i test ripetibili. Per verificarle aggiungeremmo una prova di integrazione con servizi locali controllati.
