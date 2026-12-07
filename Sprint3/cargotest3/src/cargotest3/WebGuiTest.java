package main.java.sprint3.test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Test webgui: WebSocket /ws del JavalinServer.
 *
 * Il test si comporta come la pagina HTML:
 *  - manda "requestToLoad" sulla WebSocket
 *  - legge i messaggi della webgui (loadAccepted, loadRejected, loadRetryLater, outOfService)
 * e come il Pico:
 *  - manda le distanze su "sonar/distance"
 *
 * Prima di lanciarlo: broker MQTT attivo, sistema qak avviato con la webgui
 * (non la mockwebgui), Pico spento.
 */
public class WebGuiTest {

    // porta del JavalinServer: la pagina usa location.host, qui va scritta a mano
    private static final String WS_URL = "ws://localhost:8080/ws";

    private MqttClient mqtt;
    private WebSocket ws;
    private int msgId = 0;

    // messaggi ricevuti dalla webgui sulla WebSocket
    private final List<String> wsMessages = new ArrayList<>();

    @Before
    public void setUp() throws Exception {
        mqtt = new MqttClient("tcp://localhost:1883", "test-webgui");
        mqtt.connect();

        ws = HttpClient.newHttpClient().newWebSocketBuilder()
                .buildAsync(URI.create(WS_URL), new WebSocket.Listener() {
                    private final StringBuilder buf = new StringBuilder();

                    @Override
                    public CompletionStage<?> onText(WebSocket w, CharSequence data, boolean last) {
                        buf.append(data);
                        if (last) {
                            synchronized (wsMessages) {
                                wsMessages.add(buf.toString());
                            }
                            buf.setLength(0);
                        }
                        w.request(1);
                        return null;
                    }
                })
                .get(5, TimeUnit.SECONDS);
    }

    @After
    public void tearDown() throws Exception {
        sendDistance(15.0, 1); // distanza normale: il sonar riparte da zero
        try {
            ws.sendClose(WebSocket.NORMAL_CLOSURE, "fine test").get(2, TimeUnit.SECONDS);
        } catch (Exception e) {
            // la webgui potrebbe aver gia' chiuso: va bene lo stesso
        }
        mqtt.disconnect();
        mqtt.close();
    }

    // ---- helper -----------------------------------------------------------

    private void clearWs() {
        synchronized (wsMessages) {
            wsMessages.clear();
        }
    }

    /** Primo messaggio ricevuto che contiene "text", oppure null. */
    private String find(String text) {
        synchronized (wsMessages) {
            for (String m : wsMessages) {
                if (m.contains(text)) return m;
            }
        }
        return null;
    }

    private int count(String text) {
        int n = 0;
        synchronized (wsMessages) {
            for (String m : wsMessages) {
                if (m.contains(text)) n++;
            }
        }
        return n;
    }

    /** Quello che fa il bottone "Richiesta di carico" della pagina. */
    private void requestToLoad() throws Exception {
        ws.sendText("requestToLoad", true).get(5, TimeUnit.SECONDS);
    }

    /**
     * Manda la stessa distanza una volta al secondo per "seconds" secondi (come il Pico).
     * Ritorna true se nel frattempo la webgui manda un messaggio che contiene "expected".
     */
    private boolean sendDistanceAndWaitWs(double distance, int seconds, String expected) throws Exception {
        for (int i = 0; i < seconds; i++) {
            String payload = "msg(sonarDistance,event,pico,none,distance(" + distance + ")," + (msgId++) + ")";
            mqtt.publish("sonar/distance", payload.getBytes(), 0, false);
            Thread.sleep(1000);
            if (find(expected) != null) return true;
        }
        return false;
    }

    private void sendDistance(double distance, int seconds) throws Exception {
        sendDistanceAndWaitWs(distance, seconds, "nessun-messaggio");
    }

    // ---------------------------------------------------------------------

    @Test
    public void testLaWebguiAccettaLaConnessione() {
        assertFalse(ws.isInputClosed());
        assertFalse(ws.isOutputClosed());
    }

    @Test
    public void testCaricoAccettato() throws Exception {
        sendDistance(15.0, 3); // nessun container, sonar stabile
        clearWs();

        requestToLoad();
        assertTrue(sendDistanceAndWaitWs(15.0, 60, "loadAccepted"));

        // la pagina legge lo slot con la regex nome(arg): il formato deve essere quello
        String msg = find("loadAccepted").trim();
        assertTrue("formato inatteso: " + msg, msg.matches("loadAccepted\\(\\w+\\)"));

        // nessun container arriva: attendo il timeout dei 30s per lasciare il sistema pulito
        sendDistance(15.0, 35);
    }

    @Test
    public void testContainerGiaPresenteRetryLater() throws Exception {
        sendDistance(5.0, 3); // container gia' sull'IOPort
        clearWs();

        requestToLoad();
        assertTrue(sendDistanceAndWaitWs(5.0, 45, "loadRetryLater"));
        assertFalse(find("loadAccepted") != null);
    }

    @Test
    public void testSonarGuastoArrivaOutOfService() throws Exception {
        clearWs();
        // 999 = il Pico non riceve eco: dopo 3s il sonar emette outOfService
        assertTrue(sendDistanceAndWaitWs(999.0, 10, "outOfService"));
    }

    @Test
    public void testOutOfServiceSiRipeteEPoiSmette() throws Exception {
        clearWs();
        // la pagina resta "Out of service" solo se outOfService arriva almeno ogni 4,5 s
        sendDistance(999.0, 12);
        assertTrue("outOfService ricevuti: " + count("outOfService"), count("outOfService") >= 2);

        // distanza normale: dopo un attimo outOfService non deve piu' arrivare
        sendDistance(15.0, 2);
        clearWs();
        assertFalse(sendDistanceAndWaitWs(15.0, 6, "outOfService"));
    }

    @Test
    public void testRichiestaDuranteGuastoRetryLater() throws Exception {
        clearWs();
        assertTrue(sendDistanceAndWaitWs(999.0, 10, "outOfService"));

        clearWs();
        requestToLoad();
        assertTrue(sendDistanceAndWaitWs(999.0, 15, "loadRetryLater"));
        assertFalse(find("loadAccepted") != null);

        sendDistance(15.0, 5); // sonar di nuovo a posto prima del prossimo test
    }
}
