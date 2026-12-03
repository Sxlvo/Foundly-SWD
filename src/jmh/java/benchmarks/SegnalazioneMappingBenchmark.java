package benchmarks;

import com.mysql.cj.protocol.a.MysqlTextValueDecoder;
import com.mysql.cj.protocol.a.NativePacketPayload;
import com.mysql.cj.protocol.a.result.TextBufferRow;
import com.mysql.cj.result.DefaultColumnDefinition;
import model.bean.Segnalazione;
import model.dao.SegnalazioneDAO;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.ResultSet;

import static com.mysql.cj.protocol.a.NativeConstants.StringSelfDataType.STRING_LENENC;

@State(Scope.Thread)
public class SegnalazioneMappingBenchmark {
    @Param({"1", "8"})
    public int imageMiB;

    private final SegnalazioneDAO dao = new SegnalazioneDAO();
    private Method mapRow;
    private ResultSet resultSet;

    @Setup
    public void setup() throws NoSuchMethodException {
        byte[] image = new byte[imageMiB * 1024 * 1024];
        var packet = new NativePacketPayload(image.length + 9);
        packet.writeBytes(STRING_LENENC, image);
        packet.setPosition(0);
        var row = new TextBufferRow(packet, new DefaultColumnDefinition(),
                null, new MysqlTextValueDecoder());

        resultSet = (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(), new Class<?>[]{ResultSet.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getBytes" -> row.getBytes(0);
                    case "getLong" -> 0L;
                    case "getObject", "getTimestamp" -> null;
                    case "getString" -> switch ((String) args[0]) {
                        case "tipo_segnalazione" -> "OGGETTO";
                        case "stato" -> "APERTA";
                        case "immagine_content_type" -> "image/jpeg";
                        default -> null;
                    };
                    default -> throw new UnsupportedOperationException(method.getName());
                });

        mapRow = SegnalazioneDAO.class.getDeclaredMethod("mapRow", ResultSet.class);
        mapRow.setAccessible(true);
    }

    @Benchmark
    public Segnalazione mapReport() throws ReflectiveOperationException {
        return (Segnalazione) mapRow.invoke(dao, resultSet);
    }
}