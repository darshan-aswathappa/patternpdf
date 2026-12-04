package edu.neu.patternpdf.api;

import edu.neu.patternpdf.api.dto.FileDto;
import edu.neu.patternpdf.application.PdfFacade;
import edu.neu.patternpdf.application.PdfFacade.FileDownload;
import edu.neu.patternpdf.application.PdfFacade.UploadRequest;
import io.swagger.v3.oas.annotations.Operation;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Upload and download of files. */
@RestController
@RequestMapping("/api/files")
public class FileController {

    private final PdfFacade facade;

    public FileController(PdfFacade facade) {
        this.facade = facade;
    }

    @Operation(summary = "Upload one or more PDF/JPG/PNG files; each passes the validation chain. "
            + "Set allowEncrypted=true only for files meant for the Remove Password tool")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public List<FileDto> upload(@RequestHeader(value = ClientIds.HEADER, required = false) String clientHeader,
                                @RequestPart("files") List<MultipartFile> files,
                                @RequestParam(defaultValue = "false") boolean allowEncrypted) {
        String clientId = ClientIds.require(clientHeader);
        List<UploadRequest> uploads = files.stream().map(FileController::toUpload).toList();
        return facade.uploadFiles(clientId, uploads, allowEncrypted).stream().map(FileDto::from).toList();
    }

    @Operation(summary = "Download a stored file")
    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@RequestHeader(value = ClientIds.HEADER, required = false) String clientHeader,
                                           @PathVariable UUID id) {
        FileDownload download = facade.downloadFile(ClientIds.require(clientHeader), id);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(download.file().getOriginalName(), java.nio.charset.StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, HttpHeaders.CONTENT_DISPOSITION)
                .contentType(MediaType.parseMediaType(download.file().getContentType()))
                .contentLength(download.content().length)
                .body(download.content());
    }

    private static UploadRequest toUpload(MultipartFile file) {
        try {
            return new UploadRequest(file.getOriginalFilename(), file.getContentType(), file.getBytes());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read uploaded file", e);
        }
    }
}
