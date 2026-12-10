package edu.neu.patternpdf.domain.cache;

import edu.neu.patternpdf.domain.file.Hashing;
import edu.neu.patternpdf.domain.operation.InputFile;
import edu.neu.patternpdf.domain.operation.OperationContext;
import edu.neu.patternpdf.domain.operation.OperationResult;
import edu.neu.patternpdf.domain.operation.OutputArtifact;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.trace.Trace;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pattern: Proxy - Role: Proxy (caching; real subject: any
 * {@link PdfOperation})
 * Why: Same interface as the operation it stands in for, so callers cannot tell
 * caching exists. Before
 * delegating it looks up {@code sha256(inputs + type + normalized options)}; on
 * a hit it returns a fresh copy
 * of the earlier output at once and marks the result {@code cached}. The cache
 * keeps its own copy of each
 * result, so it stays valid even when the job's file is deleted (a pipeline
 * removes its intermediate files).
 */
public class CachingOperationProxy implements PdfOperation {

    private static final Logger LOG = LoggerFactory.getLogger(CachingOperationProxy.class);
    private static final int KEY_PREFIX = 12;

    private final PdfOperation subject;
    private final String fingerprint;
    private final ResultCache cache;
    private final FileStorage storage;

    public CachingOperationProxy(PdfOperation subject, String fingerprint, ResultCache cache, FileStorage storage) {
        this.subject = subject;
        this.fingerprint = fingerprint;
        this.cache = cache;
        this.storage = storage;
    }

    @Override
    public String type() {
        return subject.type();
    }

    public PdfOperation subject() {
        return subject;
    }

    @Override
    public OperationResult apply(OperationContext context) {
        if (Trace.active()) {
            // A demo run wants the whole flow every time, so it never short-circuits on an
            // earlier result.
            return subject.apply(context);
        }
        String key = CacheKeys.key(fingerprint, inputHashes(context.inputs()));
        Optional<List<OutputArtifact>> hit = cache.get(key).filter(this::stillStored);
        if (hit.isPresent()) {
            LOG.info("Cache hit for {} (key {})", type(), key.substring(0, KEY_PREFIX));
            context.progress().report(100);
            return new OperationResult(copies(hit.get()), true);
        }
        cache.evict(key);
        OperationResult result = subject.apply(context);
        cache.put(key, copies(result.outputs()));
        LOG.info("Cache miss for {} (key {}); result stored", type(), key.substring(0, KEY_PREFIX));
        return new OperationResult(result.outputs(), result.cached());
    }

    private List<String> inputHashes(List<InputFile> inputs) {
        return inputs.stream()
                .map(input -> input.sha256() != null ? input.sha256()
                        : Hashing.sha256Hex(storage.read(input.storageKey())))
                .toList();
    }

    private boolean stillStored(List<OutputArtifact> outputs) {
        return outputs.stream().allMatch(output -> storage.exists(output.storageKey()));
    }

    /**
     * Every job and the cache own their files separately, so outputs are copied in
     * both directions.
     */
    private List<OutputArtifact> copies(List<OutputArtifact> outputs) {
        List<OutputArtifact> copies = new ArrayList<>();
        for (OutputArtifact output : outputs) {
            copies.add(new OutputArtifact(storage.put(storage.read(output.storageKey())), output.metadata()));
        }
        return copies;
    }
}
