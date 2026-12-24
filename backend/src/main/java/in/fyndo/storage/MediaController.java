package in.fyndo.storage;

import in.fyndo.security.UserPrincipal;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/media")
public class MediaController {
    private final MediaAccessService media;
    public MediaController(MediaAccessService media) { this.media = media; }

    @GetMapping("/{fileName:.+}")
    public ResponseEntity<byte[]> read(@PathVariable String fileName, @AuthenticationPrincipal UserPrincipal principal) {
        FileStorageService.StoredMedia stored = media.read(fileName, principal);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_TYPE, stored.contentType())
                .cacheControl(CacheControl.noStore()).body(stored.bytes());
    }
}
