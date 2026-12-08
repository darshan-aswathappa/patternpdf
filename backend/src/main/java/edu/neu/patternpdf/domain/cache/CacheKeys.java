package edu.neu.patternpdf.domain.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import edu.neu.patternpdf.domain.file.Hashing;
import edu.neu.patternpdf.domain.operation.OperationOptions;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Builds cache keys: {@code sha256(type + normalized options + sha256 of each input, in order)}. Options are the
 * bound, typed record serialized with sorted keys, so {@code "90"} and {@code 90} give the same key. The key is
 * a hash, so secrets inside the options are never kept in readable form.
 */
public final class CacheKeys {

    private static final ObjectMapper CANONICAL = JsonMapper.builder()
            .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
            .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
            .build();

    private CacheKeys() {
    }

    /** Identifies "this tool with these options"; computed once when the operation is created. */
    public static String fingerprint(String type, OperationOptions options) {
        try {
            return type + "\n" + CANONICAL.writeValueAsString(options);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Options of " + type + " cannot be serialized", e);
        }
    }

    /** The cache key for running the fingerprinted operation on inputs with these hashes. */
    public static String key(String fingerprint, List<String> inputHashes) {
        String material = fingerprint + "\n" + String.join(",", inputHashes);
        return Hashing.sha256Hex(material.getBytes(StandardCharsets.UTF_8));
    }
}
