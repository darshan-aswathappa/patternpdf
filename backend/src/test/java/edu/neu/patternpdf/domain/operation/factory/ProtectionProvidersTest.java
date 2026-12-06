package edu.neu.patternpdf.domain.operation.factory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.neu.patternpdf.domain.operation.EncryptOperation;
import edu.neu.patternpdf.domain.operation.ExtractTextOperation;
import edu.neu.patternpdf.domain.operation.RemovePasswordOperation;
import edu.neu.patternpdf.domain.operation.options.EncryptOptions;
import edu.neu.patternpdf.domain.operation.options.ExtractTextOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

class ProtectionProvidersTest {

    private static final ValidatorFactory VALIDATORS = Validation.buildDefaultValidatorFactory();

    private final PdfEngine engine = mock(PdfEngine.class);
    private final FileStorage storage = mock(FileStorage.class);
    private final OperationFactory factory = new OperationFactory(List.of(
            new ExtractTextOperationProvider(engine, storage),
            new RemovePasswordOperationProvider(engine, storage),
            new EncryptOperationProvider(engine, storage)),
            new OptionsBinder(new ObjectMapper(), VALIDATORS.getValidator()));

    @AfterAll
    static void close() {
        VALIDATORS.close();
    }

    @Test
    void toolsAreRegisteredInDisplayOrder() {
        assertThat(factory.descriptors()).extracting(ToolDescriptor::type)
                .containsExactly("encrypt", "remove-password", "extract-text");
        assertThat(factory.descriptor("remove-password").inputKind()).isEqualTo(ToolDescriptor.InputKind.PROTECTED_PDF);
    }

    @Test
    void encryptBindsBooleansFromTheSelectStrings() {
        ConfiguredOperation configured = factory.create("encrypt", Map.of("userPassword", "pw", "allowCopying", "true"));
        assertThat(configured.operation()).isInstanceOf(EncryptOperation.class);
        assertThat(configured.options()).isEqualTo(new EncryptOptions("pw", null, true, true));
    }

    @Test
    void encryptRequiresAUserPassword() {
        assertThatThrownBy(() -> factory.create("encrypt", Map.of()))
                .isInstanceOf(InvalidOptionsException.class).hasMessageContaining("userPassword");
    }

    @Test
    void passwordsAreLeftOutOfThePersistableOptions() {
        ConfiguredOperation configured = factory.create("encrypt",
                Map.of("userPassword", "secret-1", "ownerPassword", "secret-2", "allowPrinting", "false"));
        assertThat(configured.normalizedOptions()).containsKeys("userPassword", "ownerPassword");
        assertThat(configured.persistableOptions())
                .containsOnly(Map.entry("allowPrinting", "false"), Map.entry("allowCopying", "false"));
        assertThat(factory.descriptor("encrypt").secretOptionNames())
                .containsExactlyInAnyOrder("userPassword", "ownerPassword");
    }

    @Test
    void removePasswordPasswordIsOptionalButSecret() {
        ConfiguredOperation configured = factory.create("remove-password", Map.of("password", "pw"));
        assertThat(configured.operation()).isInstanceOf(RemovePasswordOperation.class);
        assertThat(configured.persistableOptions()).isEmpty();
        assertThat(factory.create("remove-password", Map.of()).operation()).isInstanceOf(RemovePasswordOperation.class);
    }

    @Test
    void extractTextValidatesThePageSyntax() {
        ConfiguredOperation configured = factory.create("extract-text", Map.of("pages", "1-2"));
        assertThat(configured.operation()).isInstanceOf(ExtractTextOperation.class);
        assertThat(configured.options()).isEqualTo(new ExtractTextOptions("1-2"));
        assertThat(configured.persistableOptions()).isEqualTo(configured.normalizedOptions());
        assertThatThrownBy(() -> factory.create("extract-text", Map.of("pages", "one")))
                .isInstanceOf(InvalidOptionsException.class).hasMessageContaining("1-3,5,8-10");
    }
}
