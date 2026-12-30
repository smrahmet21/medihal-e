package com.medihale.e2e;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

/** Test kalırsa, tarayıcı kapanmadan önce sayfanın görüntüsünü alır. */
class EkranGoruntusu implements AfterTestExecutionCallback {

    private static final Path KLASOR = Path.of("target/ekran-goruntuleri");

    private final Supplier<WebDriver> tarayici;

    EkranGoruntusu(Supplier<WebDriver> tarayici) {
        this.tarayici = tarayici;
    }

    @Override
    public void afterTestExecution(ExtensionContext test) throws IOException {
        if (test.getExecutionException().isEmpty()) {
            return;
        }
        byte[] goruntu = ((TakesScreenshot) tarayici.get()).getScreenshotAs(OutputType.BYTES);
        Files.createDirectories(KLASOR);
        Files.write(KLASOR.resolve(test.getRequiredTestClass().getSimpleName() + "-"
                + test.getRequiredTestMethod().getName() + ".png"), goruntu);
    }
}
