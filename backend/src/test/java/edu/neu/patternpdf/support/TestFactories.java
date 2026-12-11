package edu.neu.patternpdf.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.neu.patternpdf.domain.operation.factory.CompressOperationProvider;
import edu.neu.patternpdf.domain.operation.factory.EncryptOperationProvider;
import edu.neu.patternpdf.domain.operation.factory.ExtractTextOperationProvider;
import edu.neu.patternpdf.domain.operation.factory.ImagesToPdfOperationProvider;
import edu.neu.patternpdf.domain.operation.factory.MergeOperationProvider;
import edu.neu.patternpdf.domain.operation.factory.OperationFactory;
import edu.neu.patternpdf.domain.operation.factory.OperationProvider;
import edu.neu.patternpdf.domain.operation.factory.OptionsBinder;
import edu.neu.patternpdf.domain.operation.factory.OrganizeOperationProvider;
import edu.neu.patternpdf.domain.operation.factory.PageNumbersOperationProvider;
import edu.neu.patternpdf.domain.operation.factory.PdfToImagesOperationProvider;
import edu.neu.patternpdf.domain.operation.factory.RemovePasswordOperationProvider;
import edu.neu.patternpdf.domain.operation.factory.RotateOperationProvider;
import edu.neu.patternpdf.domain.operation.factory.ScanMetadataOperationProvider;
import edu.neu.patternpdf.domain.operation.factory.SplitOperationProvider;
import edu.neu.patternpdf.domain.operation.factory.StripMetadataOperationProvider;
import edu.neu.patternpdf.domain.operation.factory.WatermarkOperationProvider;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;

/** Builds an {@link OperationFactory} with every registered tool, as Spring would. */
public final class TestFactories {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    private TestFactories() {
    }

    public static List<OperationProvider<?>> allProviders(PdfEngine engine, FileStorage storage) {
        return List.of(
                new MergeOperationProvider(engine, storage),
                new SplitOperationProvider(engine, storage),
                new RotateOperationProvider(engine, storage),
                new CompressOperationProvider(engine, storage),
                new PdfToImagesOperationProvider(engine, storage),
                new ImagesToPdfOperationProvider(engine, storage),
                new WatermarkOperationProvider(engine, storage),
                new PageNumbersOperationProvider(engine, storage),
                new EncryptOperationProvider(engine, storage),
                new RemovePasswordOperationProvider(engine, storage),
                new ExtractTextOperationProvider(engine, storage),
                new OrganizeOperationProvider(engine, storage),
                new ScanMetadataOperationProvider(engine, storage),
                new StripMetadataOperationProvider(engine, storage));
    }

    public static OptionsBinder binder() {
        return new OptionsBinder(new ObjectMapper(), VALIDATOR);
    }

    public static OperationFactory factory(PdfEngine engine, FileStorage storage) {
        return new OperationFactory(allProviders(engine, storage), binder());
    }
}
