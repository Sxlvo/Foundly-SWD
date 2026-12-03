package benchmarks;

import model.utils.PasswordUtils;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

@State(Scope.Thread)
public class PasswordBenchmark {

    private static final String PASSWORD = "PasswordDiProva123!";
    private String passwordHash;

    @Setup
    public void prepareHash() {
        passwordHash = PasswordUtils.hashPassword(PASSWORD);
    }

    @Benchmark
    public String hashPassword() {
        return PasswordUtils.hashPassword(PASSWORD);
    }

    @Benchmark
    public boolean checkCorrectPassword() {
        return PasswordUtils.checkPassword(PASSWORD, passwordHash);
    }

    @Benchmark
    public boolean checkWrongPassword() {
        return PasswordUtils.checkPassword("PasswordErrata123!", passwordHash);
    }
}
