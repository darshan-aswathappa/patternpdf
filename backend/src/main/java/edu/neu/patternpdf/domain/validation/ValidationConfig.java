package edu.neu.patternpdf.domain.validation;

import edu.neu.patternpdf.infrastructure.config.PatternPdfProperties;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Pattern: Chain of Responsibility - Role: Client (assembles the chain)
 * Why: The only place that decides which checks run and in what order. Cheap
 * checks run first;
 * the PDF is parsed at most once and shared by the encryption, corruption and
 * page-count handlers.
 */
@Configuration
public class ValidationConfig {

    @Bean
    public UploadValidator uploadValidationChain(PdfEngine engine, PatternPdfProperties properties) {
        UploadValidator head = new FileSizeValidator(properties.upload().maxFileSizeBytes());
        head.linkWith(new FileTypeValidator())
                .linkWith(new EncryptionValidator(engine))
                .linkWith(new CorruptionValidator(engine))
                .linkWith(new PageCountValidator(engine, properties.upload().maxPages()));
        return head;
    }
}
