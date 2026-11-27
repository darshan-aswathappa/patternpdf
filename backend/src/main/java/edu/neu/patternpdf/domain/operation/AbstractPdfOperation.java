package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.domain.file.FileMetadata;
import edu.neu.patternpdf.domain.file.Hashing;
import edu.neu.patternpdf.domain.file.StoredFile;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pattern: Template Method — Role: AbstractClass
 * Why: Every tool shares validate → load → process → save → cleanup. {@link #apply} fixes that skeleton
 * (and is final), so subclasses only write {@link #process} and can never forget to close documents.
 */
public abstract class AbstractPdfOperation implements PdfOperation {

    private static final Logger LOG = LoggerFactory.getLogger(AbstractPdfOperation.class);
    private static final int PROGRESS_LOADED = 15;
    private static final int PROGRESS_PROCESSED = 80;
    private static final int PROGRESS_SAVED = 95;

    protected final PdfEngine engine;
    protected final FileStorage storage;

    protected AbstractPdfOperation(PdfEngine engine, FileStorage storage) {
        this.engine = engine;
        this.storage = storage;
    }

    @Override
    public final OperationResult apply(OperationContext ctx) {
        validateInputs(ctx);
        List<PDDocument> docs = load(ctx);
        List<PDDocument> outputs = List.of();
        try {
            ctx.progress().report(PROGRESS_LOADED);
            outputs = process(docs, ctx);
            ctx.progress().report(PROGRESS_PROCESSED);
            OperationResult result = save(outputs, ctx);
            ctx.progress().report(PROGRESS_SAVED);
            return result;
        } finally {
            cleanup(docs, outputs);
        }
    }

    /** Primitive operation: the one step every subclass must provide. */
    protected abstract List<PDDocument> process(List<PDDocument> docs, OperationContext ctx);

    /** Hook: default requires at least one PDF input. */
    protected void validateInputs(OperationContext ctx) {
        if (ctx.inputs().isEmpty()) {
            throw new OperationException(type() + " needs at least one input file");
        }
        requireContentType(ctx, StoredFile.PDF, "PDF");
    }

    /** Hook: default loads each input as a PDF through the {@link PdfEngine}. */
    protected List<PDDocument> load(OperationContext ctx) {
        List<PDDocument> docs = new ArrayList<>();
        try {
            for (InputFile input : ctx.inputs()) {
                docs.add(engine.load(storage.read(input.storageKey())));
            }
            return docs;
        } catch (RuntimeException e) {
            closeAll(docs);
            throw e;
        }
    }

    /** Hook: default writes one PDF, or a zip when several documents are produced. */
    protected OperationResult save(List<PDDocument> outputs, OperationContext ctx) {
        if (outputs.isEmpty()) {
            throw new OperationException(type() + " produced no output");
        }
        String base = ctx.baseName() + "-" + type();
        if (outputs.size() == 1) {
            PDDocument doc = outputs.get(0);
            return OperationResult.of(store(engine.toBytes(doc), base + ".pdf", StoredFile.PDF, engine.pageCount(doc)));
        }
        List<ZipPackager.Entry> entries = new ArrayList<>();
        for (int i = 0; i < outputs.size(); i++) {
            ctx.progress().checkCancelled();
            String name = String.format("%s-part-%02d.pdf", ctx.baseName(), i + 1);
            entries.add(new ZipPackager.Entry(name, engine.toBytes(outputs.get(i))));
        }
        return OperationResult.of(store(ZipPackager.zip(entries), base + ".zip", ZipPackager.CONTENT_TYPE, null));
    }

    /** Writes bytes to storage and describes them as an output artifact. */
    protected final OutputArtifact store(byte[] content, String fileName, String contentType, Integer pageCount) {
        String key = storage.put(content);
        FileMetadata metadata = new FileMetadata(fileName, contentType, content.length, pageCount,
                Hashing.sha256Hex(content));
        return new OutputArtifact(key, metadata);
    }

    protected final void requireContentType(OperationContext ctx, String contentType, String label) {
        for (InputFile input : ctx.inputs()) {
            if (!contentType.equals(input.contentType())) {
                throw new OperationException(type() + " only accepts " + label + " files, got "
                        + input.originalName());
            }
        }
    }

    private void cleanup(List<PDDocument> docs, List<PDDocument> outputs) {
        Set<PDDocument> all = Collections.newSetFromMap(new IdentityHashMap<>());
        all.addAll(outputs);
        all.addAll(docs);
        closeAll(all);
    }

    private static void closeAll(Iterable<PDDocument> docs) {
        for (PDDocument doc : docs) {
            try {
                doc.close();
            } catch (IOException e) {
                LOG.warn("Failed to close PDF document", e);
            }
        }
    }
}
