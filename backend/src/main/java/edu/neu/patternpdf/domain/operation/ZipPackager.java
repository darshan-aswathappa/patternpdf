package edu.neu.patternpdf.domain.operation;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Packs multi-file outputs (split parts, rendered pages) into a single in-memory zip. */
public final class ZipPackager {

    public static final String CONTENT_TYPE = "application/zip";

    /** One file inside the archive. */
    public record Entry(String name, byte[] content) { }

    private ZipPackager() {
    }

    public static byte[] zip(List<Entry> entries) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(buffer)) {
            for (Entry entry : entries) {
                zip.putNextEntry(new ZipEntry(entry.name()));
                zip.write(entry.content());
                zip.closeEntry();
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not build zip archive", e);
        }
        return buffer.toByteArray();
    }
}
