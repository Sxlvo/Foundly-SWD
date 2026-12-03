package model.utils;

import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;

import static org.junit.platform.engine.discovery.DiscoverySelectors.selectMethod;

@State(Scope.Thread)
public class PasswordUtilsTest_JU5Benchmark {

    private final Launcher launcher = LauncherFactory.create();

    private void runBenchmark(String className, String methodName) {
        LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request()
                .selectors(selectMethod(className, methodName))
                .build();
        var listener = new SummaryGeneratingListener();
        this.launcher.execute(request, listener);

        var summary = listener.getSummary();
        if (summary.getTestsFoundCount() != 1 || summary.getTestsSucceededCount() != 1) {
            throw new IllegalStateException("Test JUnit non riuscito: " + methodName);
        }
    }

    @Benchmark
    public void benchmark_testHashAndCheck() {
        this.runBenchmark("model.utils.PasswordUtilsTest", "testHashAndCheck");
    }

    @Benchmark
    public void benchmark_testCheckPassword_HashNonValido() {
        this.runBenchmark("model.utils.PasswordUtilsTest", "testCheckPassword_HashNonValido");
    }
}
