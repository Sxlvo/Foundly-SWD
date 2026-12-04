package model.service;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.lang.reflect.Field;
import java.net.InetAddress;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;

class EmailServiceTest {

    private EmailService emailService;
    private MockedStatic<Transport> transportMock;

    @BeforeEach
    void setUp() {
        transportMock = Mockito.mockStatic(Transport.class);
        emailService = new EmailService(Runnable::run);
    }

    @AfterEach
    void tearDown() {
        transportMock.close();
    }

    private String captureSentHtmlAndAssertHeader(String expectedTo, String expectedSubjectPart) throws Exception {
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        transportMock.verify(() -> Transport.send(captor.capture()));
        MimeMessage msg = captor.getValue();

        assertTrue(msg.getFrom()[0].toString().contains("foundly.app@gmail.com"));
        assertEquals(expectedTo, msg.getRecipients(Message.RecipientType.TO)[0].toString());
        assertTrue(msg.getSubject().contains(expectedSubjectPart));

        MimeMultipart mp = (MimeMultipart) msg.getContent();
        MimeBodyPart part = (MimeBodyPart) mp.getBodyPart(0);
        return part.getContent().toString();
    }

    @Test
    void testInviaCodiceRecuperoPassword() throws Exception {
        emailService.inviaCodiceRecuperoPassword("user@test.it", "654321");

        String html = captureSentHtmlAndAssertHeader("user@test.it", "Codice di Recupero");
        assertTrue(html.contains("654321"));
        assertTrue(html.contains("Recupero Password"));
    }

    @Test
    void testInviaAccettazioneDropPoint() throws Exception {
        emailService.inviaAccettazioneDropPoint("dp@test.it", "Bar Centrale & <script>alert(1)</script>");

        String html = captureSentHtmlAndAssertHeader("dp@test.it", "Drop-Point Approvato");
        assertTrue(html.contains("Bar Centrale &amp; &lt;script&gt;alert(1)&lt;/script&gt;"));
        assertEquals("", EmailService.escapeHtml(null));
        assertEquals("&quot;&#39;", EmailService.escapeHtml("\"'"));
    }

    @Test
    void testInviaNotificaNuovoReclamo() throws Exception {
        emailService.inviaNotificaNuovoReclamo("finder@test.it", "Zaino Nero", "mario99");

        String html = captureSentHtmlAndAssertHeader("finder@test.it", "Nuovo Reclamo");
        assertTrue(html.contains("Zaino Nero"));
        assertTrue(html.contains("@mario99"));
    }

    @Test
    void testInviaReclamoAccettatoOwner_ConCodiceESenzaCodice() throws Exception {
        emailService.inviaReclamoAccettatoOwner("owner@test.it", "Portafoglio", "Luca", "XYZ-99");
        String htmlConCodice = captureSentHtmlAndAssertHeader("owner@test.it", "Reclamo Accettato");
        assertTrue(htmlConCodice.contains("XYZ-99"));

        transportMock.clearInvocations();
        emailService.inviaReclamoAccettatoOwner("owner@test.it", "Portafoglio", "Luca", "   ");
        String htmlDiretta = captureSentHtmlAndAssertHeader("owner@test.it", "Reclamo Accettato");
        assertTrue(htmlDiretta.contains("Consegna Diretta"));
    }

    @Test
    void testInviaConfermaAccettazioneFinder_ConCodiceESenzaCodice() throws Exception {
        emailService.inviaConfermaAccettazioneFinder("finder@test.it", "Chiavi", "Anna", "ABC123", "Tabacchi Blu");
        String htmlDp = captureSentHtmlAndAssertHeader("finder@test.it", "Hai accettato il reclamo");
        assertTrue(htmlDp.contains("ABC123"));
        assertTrue(htmlDp.contains("Tabacchi Blu"));

        transportMock.clearInvocations();
        emailService.inviaConfermaAccettazioneFinder("finder@test.it", "Chiavi", "Anna", null, null);
        String htmlDiretta = captureSentHtmlAndAssertHeader("finder@test.it", "Hai accettato il reclamo");
        assertTrue(htmlDiretta.contains("Consegna Diretta"));
    }

    @Test
    void testInviaNotificaAdminNuovoDropPoint() throws Exception {
        emailService.inviaNotificaAdminNuovoDropPoint("admin@test.it", "Cartoleria Sud", "Salerno");

        String html = captureSentHtmlAndAssertHeader("admin@test.it", "Nuova richiesta Drop-Point");
        assertTrue(html.contains("Cartoleria Sud"));
        assertTrue(html.contains("Salerno"));
    }

    @Test
    void testInviaEmail_DestinatarioNulloOVuoto_EDefaultConstructor() throws Exception {
        emailService.inviaCodiceRecuperoPassword(null, "111111");
        emailService.inviaCodiceRecuperoPassword("   ", "111111");
        transportMock.verify(() -> Transport.send(any(Message.class)), never());

        EmailService defaultService = new EmailService();
        Field sessionField = EmailService.class.getDeclaredField("session");
        sessionField.setAccessible(true);
        Session session = (Session) sessionField.get(defaultService);
        PasswordAuthentication auth = session.requestPasswordAuthentication(
                InetAddress.getLoopbackAddress(), 587, "smtp", "", "");
        assertNotNull(auth);
        assertEquals("foundly.app@gmail.com", auth.getUserName());
    }

    @Test
    void testInviaEmail_GestioneMessagingException() {
        AtomicBoolean eseguito = new AtomicBoolean(false);
        EmailService service = new EmailService(r -> {
            eseguito.set(true);
            r.run();
        });
        transportMock.when(() -> Transport.send(any(Message.class)))
                .thenThrow(new MessagingException("SMTP offline"));

        service.inviaCodiceRecuperoPassword("user@test.it", "000000");
        assertTrue(eseguito.get());
    }
}
