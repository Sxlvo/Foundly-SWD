# Lab 3 · Unit Testing

La suite di partenza contava **177 test passati** (`./mvnw clean verify`). Abbiamo preso come riferimento `LoginServletTest`, `RegistrazioneDropPointServletTest` e `UtenteServiceTest`, che usano Mockito per simulare servizi, DAO, `ConPool` e oggetti Jakarta Servlet senza avviare Tomcat o MySQL.

## Lacune trovate

- Mancavano test dedicati per 4 controller su 20 (`RegistrazioneUtenteServlet`, `DropPointServlet`, `IndexServlet`, `SearchServlet`), inclusa tutta la registrazione cittadino.
- `LoginServletTest` non verifica la rimozione dalla sessione di un ruolo precedente (`dropPoint` o `utente`), il timeout di sessione né il testo esatto dell'errore.
- `UtenteServiceTest` usa `any(Utente.class)` in `registraUtente` senza controllare i valori iniziali del bean (`UTENTE_BASE`, punteggio `0`, `OCCHIO_DI_FALCO`) né `doSave == false`, e lascia scoperti `resetPasswordByEmail`, `aggiornaProfilo`, `cancellaUtente`, il login con email inesistente e la soglia `SHERLOCK_HOLMES`.

## Test aggiunti e difficoltà incontrate

Abbiamo creato `RegistrazioneUtenteServletTest` (**9 test**): `doGet`, registrazione valida con `trim` e redirect a `/Foundly/login?regOk=1`, account duplicato (**HTTP 409**), database indisponibile (**HTTP 503**) e 5 validazioni su input errati (campo vuoto, lunghezza eccessiva, password debole, email malformata, telefono non di 10 cifre) verificando `verifyNoInteractions(utenteService)`.

Due problemi pratici risolti:
- `RegistrazioneUtenteServlet` creava `new UtenteService()` nel campo `private final`: abbiamo aggiunto un costruttore package-private per iniettare il mock nei test, lasciando il costruttore pubblico vuoto a Tomcat.
- Nel `catch (SQLException)` la servlet chiama `GenericServlet.log(...)`, che fuori da Tomcat lanciava `IllegalStateException` per `ServletConfig` nullo: risolto simulando `ServletConfig` e `ServletContext` con `servlet.init(servletConfig)` in `@BeforeEach`.

Con `./mvnw --batch-mode --no-transfer-progress clean verify` passano **186 test su 186** e viene generato il WAR.
