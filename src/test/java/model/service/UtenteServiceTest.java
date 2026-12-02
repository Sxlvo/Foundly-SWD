package model.service;

import model.bean.Utente;
import model.bean.enums.Ruolo;
import model.dao.UtenteDAO;
import model.utils.PasswordUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class UtenteServiceTest {

    private UtenteService service;
    private AutoCloseable mocks;

    @Mock private UtenteDAO utenteDAO;

    private MockedStatic<PasswordUtils> passwordUtilsMock;

    @BeforeEach
    void setUp() throws Exception {
        mocks = MockitoAnnotations.openMocks(this);
        passwordUtilsMock = mockStatic(PasswordUtils.class);

        service = new UtenteService();
        injectMock(service, "utenteDAO", utenteDAO);
    }

    private void injectMock(Object target, String fieldName, Object mock) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, mock);
    }

    @AfterEach
    void tearDown() throws Exception {
        passwordUtilsMock.close();
        mocks.close();
    }

    @Test
    void testRegistraUtente_SuccessoEValoriDefault() throws SQLException {
        when(utenteDAO.doSave(any(Utente.class))).thenReturn(true);
        passwordUtilsMock.when(() -> PasswordUtils.hashPassword("pass")).thenReturn("hashedPass");

        boolean result = service.registraUtente("Mario", "Rossi", "mario99", "mario@email.it", "pass", "3331234567");

        assertTrue(result);
        ArgumentCaptor<Utente> captor = ArgumentCaptor.forClass(Utente.class);
        verify(utenteDAO).doSave(captor.capture());
        Utente salvato = captor.getValue();
        assertEquals("Mario", salvato.getNome());
        assertEquals("Rossi", salvato.getCognome());
        assertEquals("mario99", salvato.getUsername());
        assertEquals("mario@email.it", salvato.getEmail());
        assertEquals("3331234567", salvato.getTelefono());
        assertEquals("hashedPass", salvato.getPasswordHash());
        assertEquals(Ruolo.UTENTE_BASE, salvato.getRuolo());
        assertEquals(0, salvato.getPunteggio());
        assertEquals("OCCHIO_DI_FALCO", salvato.getBadge());
        assertNull(salvato.getImmagineProfilo());
    }

    @Test
    void testRegistraUtente_DoSaveFalseLanciaSQLException() throws SQLException {
        when(utenteDAO.doSave(any(Utente.class))).thenReturn(false);
        passwordUtilsMock.when(() -> PasswordUtils.hashPassword(anyString())).thenReturn("hashedPass");

        assertThrows(SQLException.class,
                () -> service.registraUtente("Mario", "Rossi", "mario99", "mario@email.it", "pass", "123"));
    }

    @Test
    void testRegistraUtente_EmailEsistente() throws SQLException {
        when(utenteDAO.doSave(any(Utente.class)))
                .thenThrow(new SQLIntegrityConstraintViolationException("Duplicate entry", "23000", 1062));
        passwordUtilsMock.when(() -> PasswordUtils.hashPassword(anyString())).thenReturn("hashedPass");

        boolean result = service.registraUtente("Mario", "Rossi", "mario99", "mario@email.it", "pass", "123");

        assertFalse(result);
    }

    @Test
    void testRegistraUtente_ErroreDatabase() throws SQLException {
        SQLException errore = new SQLException("INSERT command denied", "42000", 1142);
        when(utenteDAO.doSave(any(Utente.class))).thenThrow(errore);
        passwordUtilsMock.when(() -> PasswordUtils.hashPassword(anyString())).thenReturn("hashedPass");

        SQLException emessa = assertThrows(SQLException.class,
                () -> service.registraUtente("Mario", "Rossi", "mario99", "mario@email.it", "pass", "123"));

        assertSame(errore, emessa);
    }

    @Test
    void testLogin_SuccessoFallitoEUtenteNonTrovato() {
        Utente u = new Utente();
        u.setPasswordHash("hash123");

        when(utenteDAO.doRetrieveByEmail("test@email.it")).thenReturn(u);
        when(utenteDAO.doRetrieveByEmail("ignoto@email.it")).thenReturn(null);
        passwordUtilsMock.when(() -> PasswordUtils.checkPassword("passwordVera", "hash123")).thenReturn(true);
        passwordUtilsMock.when(() -> PasswordUtils.checkPassword("passwordErrata", "hash123")).thenReturn(false);

        assertSame(u, service.login("test@email.it", "passwordVera"));
        assertNull(service.login("test@email.it", "passwordErrata"));
        assertNull(service.login("ignoto@email.it", "qualsiasi"));
    }

    @Test
    void testResetPasswordByEmail() {
        when(utenteDAO.doRetrieveByEmail("assente@email.it")).thenReturn(null);
        assertFalse(service.resetPasswordByEmail("assente@email.it", "Nuova1!"));

        Utente u = new Utente();
        when(utenteDAO.doRetrieveByEmail("mario@email.it")).thenReturn(u);
        passwordUtilsMock.when(() -> PasswordUtils.hashPassword("Nuova1!")).thenReturn("nuovoHash");
        when(utenteDAO.updatePasswordByEmail("mario@email.it", "nuovoHash")).thenReturn(true, false);

        assertTrue(service.resetPasswordByEmail("mario@email.it", "Nuova1!"));
        assertEquals("nuovoHash", u.getPasswordHash());
        assertFalse(service.resetPasswordByEmail("mario@email.it", "Nuova1!"));
    }

    @Test
    void testAggiornaProfilo_TuttiICasi() {
        assertFalse(service.aggiornaProfilo(null));

        Utente idZero = new Utente();
        idZero.setId(0L);
        assertFalse(service.aggiornaProfilo(idZero));

        Utente u = new Utente();
        u.setId(1L);
        u.setUsername("mario99");

        Utente altro = new Utente();
        altro.setId(2L);
        when(utenteDAO.doRetrieveByUsername("mario99")).thenReturn(altro);
        assertFalse(service.aggiornaProfilo(u));

        // Stesso utente proprietario dello username
        when(utenteDAO.doRetrieveByUsername("mario99")).thenReturn(u);
        when(utenteDAO.updateProfilo(u)).thenReturn(true, false);
        assertTrue(service.aggiornaProfilo(u));
        assertFalse(service.aggiornaProfilo(u));

        // Username libero
        when(utenteDAO.doRetrieveByUsername("mario99")).thenReturn(null);
        when(utenteDAO.updateProfilo(u)).thenReturn(true);
        assertTrue(service.aggiornaProfilo(u));
    }

    @Test
    void testAggiornaPunteggioEBadge_SoglieECasiLimite() {
        assertFalse(service.aggiornaPunteggioEBadge(null, 5));
        Utente idZero = new Utente();
        idZero.setId(0L);
        assertFalse(service.aggiornaPunteggioEBadge(idZero, 5));

        Utente u = new Utente();
        u.setId(1L);
        u.setPunteggio(2);
        when(utenteDAO.updatePunteggioEBadge(u)).thenReturn(true);

        // Punteggio negativo riportato a 0 -> OCCHIO_DI_FALCO
        assertTrue(service.aggiornaPunteggioEBadge(u, -10));
        assertEquals(0, u.getPunteggio());
        assertEquals("OCCHIO_DI_FALCO", u.getBadge());

        // 99 -> OCCHIO_DI_FALCO
        assertTrue(service.aggiornaPunteggioEBadge(u, 99));
        assertEquals(99, u.getPunteggio());
        assertEquals("OCCHIO_DI_FALCO", u.getBadge());

        // 100 -> DETECTIVE
        assertTrue(service.aggiornaPunteggioEBadge(u, 1));
        assertEquals(100, u.getPunteggio());
        assertEquals("DETECTIVE", u.getBadge());

        // 149 -> DETECTIVE
        assertTrue(service.aggiornaPunteggioEBadge(u, 49));
        assertEquals(149, u.getPunteggio());
        assertEquals("DETECTIVE", u.getBadge());

        // 150 -> SHERLOCK_HOLMES
        assertTrue(service.aggiornaPunteggioEBadge(u, 1));
        assertEquals(150, u.getPunteggio());
        assertEquals("SHERLOCK_HOLMES", u.getBadge());

        when(utenteDAO.updatePunteggioEBadge(u)).thenReturn(false);
        assertFalse(service.aggiornaPunteggioEBadge(u, 1));
    }

    @Test
    void testMetodiRecuperoClassificaEAdmin() {
        Utente admin = new Utente();
        admin.setId(10L);
        admin.setRuolo(Ruolo.ADMIN);
        admin.setEmail("admin@foundly.it");

        Utente user = new Utente();
        user.setId(11L);
        user.setRuolo(Ruolo.UTENTE_BASE);
        user.setEmail("user@foundly.it");

        List<Utente> lista = new ArrayList<>(List.of(admin, user));
        when(utenteDAO.doRetrieveAll()).thenReturn(lista);
        when(utenteDAO.doRetrieveAllByPunteggio()).thenReturn(lista);
        when(utenteDAO.doRetrieveByEmail("admin@foundly.it")).thenReturn(admin);
        when(utenteDAO.doRetrieveById(10L)).thenReturn(admin);
        when(utenteDAO.deleteById(11L)).thenReturn(true, false);

        assertEquals(List.of("admin@foundly.it"), service.getEmailAdmins());
        assertEquals(2, service.trovaTutti().size());
        assertEquals(2, service.getClassificaUtenti().size());
        assertSame(admin, service.trovaPerEmail("admin@foundly.it"));
        assertSame(admin, service.trovaPerId(10L));
        assertTrue(service.cancellaUtente(11L));
        assertFalse(service.cancellaUtente(11L));
    }
}
