package edu.neu.patternpdf.domain.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.neu.patternpdf.domain.file.FileMetadata;
import edu.neu.patternpdf.domain.file.Hashing;
import edu.neu.patternpdf.domain.operation.InputFile;
import edu.neu.patternpdf.domain.operation.OperationContext;
import edu.neu.patternpdf.domain.operation.OperationException;
import edu.neu.patternpdf.domain.operation.OperationResult;
import edu.neu.patternpdf.domain.operation.OutputArtifact;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.options.MergeOptions;
import edu.neu.patternpdf.domain.operation.options.RotateOptions;
import edu.neu.patternpdf.support.InMemoryFileStorage;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CachingOperationProxyTest {

    private final InMemoryFileStorage storage = new InMemoryFileStorage();
    private final ResultCache cache = new ResultCache(10, Duration.ofHours(1), Clock.systemUTC());

    /** Real subject stand-in: counts calls and writes "result-N". */
    private final class Counting implements PdfOperation {
        int calls;
        boolean fail;

        @Override
        public String type() {
            return "rotate";
        }

        @Override
        public OperationResult apply(OperationContext context) {
            calls++;
            if (fail) {
                throw new OperationException("broken");
            }
            byte[] content = ("result-" + calls).getBytes(StandardCharsets.UTF_8);
            return OperationResult.of(new OutputArtifact(storage.put(content),
                    new FileMetadata("out.pdf", "application/pdf", content.length, 1, Hashing.sha256Hex(content))));
        }
    }

    private final Counting subject = new Counting();

    private CachingOperationProxy proxy(RotateOptions options) {
        return new CachingOperationProxy(subject, CacheKeys.fingerprint("rotate", options), cache, storage);
    }

    private OperationContext ctx(String content, boolean knownHash) {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        String sha = knownHash ? Hashing.sha256Hex(bytes) : null;
        return new OperationContext(List.of(new InputFile(UUID.randomUUID(), storage.put(bytes), "in.pdf",
                "application/pdf", sha)), new MergeOptions(), "client", null);
    }

    private String content(OperationResult result) {
        return new String(storage.read(result.outputs().get(0).storageKey()), StandardCharsets.UTF_8);
    }

    @Test
    void secondIdenticalRunIsServedFromTheCache() {
        CachingOperationProxy proxy = proxy(new RotateOptions(90, ""));
        OperationResult first = proxy.apply(ctx("doc", true));
        OperationResult second = proxy.apply(ctx("doc", false));

        assertThat(subject.calls).isEqualTo(1);
        assertThat(first.cached()).isFalse();
        assertThat(second.cached()).isTrue();
        assertThat(content(second)).isEqualTo("result-1");
        assertThat(second.outputs().get(0).storageKey()).as("a hit gets its own copy")
                .isNotEqualTo(first.outputs().get(0).storageKey());
        assertThat(second.outputs().get(0).metadata()).isEqualTo(first.outputs().get(0).metadata());
    }

    @Test
    void differentOptionsOrInputsMiss() {
        proxy(new RotateOptions(90, "")).apply(ctx("doc", true));
        proxy(new RotateOptions(180, "")).apply(ctx("doc", true));
        proxy(new RotateOptions(90, "")).apply(ctx("other doc", true));
        assertThat(subject.calls).isEqualTo(3);
    }

    @Test
    void theCachedCopySurvivesDeletionOfTheJobsFile() {
        CachingOperationProxy proxy = proxy(new RotateOptions(90, ""));
        OperationResult first = proxy.apply(ctx("doc", true));
        storage.delete(first.outputs().get(0).storageKey());
        OperationResult second = proxy.apply(ctx("doc", true));
        assertThat(second.cached()).isTrue();
        assertThat(content(second)).isEqualTo("result-1");
    }

    @Test
    void missesWhenTheCachedFileIsGone() {
        CachingOperationProxy proxy = proxy(new RotateOptions(90, ""));
        proxy.apply(ctx("doc", true));
        storage.keys().forEach(storage::delete);
        OperationResult second = proxy.apply(ctx("doc", true));
        assertThat(subject.calls).isEqualTo(2);
        assertThat(second.cached()).isFalse();
        assertThat(content(second)).isEqualTo("result-2");
    }

    @Test
    void failuresAreNotCached() {
        CachingOperationProxy proxy = proxy(new RotateOptions(90, ""));
        subject.fail = true;
        assertThatThrownBy(() -> proxy.apply(ctx("doc", true))).hasMessage("broken");
        subject.fail = false;
        assertThat(proxy.apply(ctx("doc", true)).cached()).isFalse();
        assertThat(subject.calls).isEqualTo(2);
    }

    @Test
    void proxyLooksLikeTheSubject() {
        CachingOperationProxy proxy = proxy(new RotateOptions(90, ""));
        assertThat(proxy.type()).isEqualTo("rotate");
        assertThat(proxy.subject()).isSameAs(subject);
    }
}
