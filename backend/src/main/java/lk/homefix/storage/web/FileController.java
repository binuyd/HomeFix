package lk.homefix.storage.web;

import jakarta.servlet.http.HttpServletRequest;
import lk.homefix.storage.service.LocalFileStorageService;
import lk.homefix.storage.service.LocalFileStorageService.StoredFile;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Serves locally stored files when presented with a valid, unexpired HMAC-signed URL.
 *
 * <p>Callers (such as {@code TechnicianDocumentAdminService}) are responsible for performing
 * ownership/role authorization before requesting a signed URL from {@code StorageService}.</p>
 */
@RestController
public class FileController {

    private static final String FILES_PREFIX = "/api/v1/files/";

    private final LocalFileStorageService localFileStorageService;

    /**
     * Creates the signed file-download controller.
     *
     * @param localFileStorageService verifies signatures and streams local files
     */
    public FileController(LocalFileStorageService localFileStorageService) {
        this.localFileStorageService = localFileStorageService;
    }

    /**
     * Streams a stored file if the signed URL is valid and unexpired.
     *
     * @param expires epoch-second expiration timestamp
     * @param sig HMAC-SHA256 signature over storage key and expiry
     * @param request HTTP request used to extract the relative storage key
     * @return file stream with resolved media type
     */
    @GetMapping("/api/v1/files/**")
    public ResponseEntity<Resource> download(
            @RequestParam("expires") long expires,
            @RequestParam("sig") String sig,
            HttpServletRequest request
    ) {
        String uri = request.getRequestURI();
        String storageKey = uri.startsWith(FILES_PREFIX)
                ? uri.substring(FILES_PREFIX.length())
                : uri;

        StoredFile storedFile = localFileStorageService.openForRead(storageKey, expires, sig);
        return ResponseEntity.ok()
                .contentType(storedFile.mediaType())
                .cacheControl(CacheControl.noStore())
                .body(storedFile.resource());
    }
}
