package com.learnhub.api;

import com.learnhub.domain.MediaFile;
import com.learnhub.dto.MediaFileDto;
import com.learnhub.exception.ApiException;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.MediaAccessService;
import com.learnhub.service.MediaService;
import com.learnhub.service.StorageService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;
import org.glassfish.jersey.media.multipart.FormDataBodyPart;
import org.glassfish.jersey.media.multipart.FormDataParam;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Course media (videos, documents, images) stored in MinIO.
 *
 * <pre>
 * POST /api/media               multipart "file"   -> 201 MediaFileDto   (trainers, admins)
 * GET  /api/media/{id}                             -> MediaFileDto
 * GET  /api/media/{id}/content  (supports Range)   -> file bytes, 206 for partial requests
 * </pre>
 *
 * <p>Read access is decided by {@link MediaAccessService}: public course thumbnails, the uploader,
 * admins, and users allowed to open a lesson that uses the file.</p>
 *
 * <p>{@code <video src>} cannot send headers, so the content URL also accepts {@code ?access_token=<jwt>}.</p>
 */
@Component
@Path("/media")
public class MediaFileResource {

    private static final Pattern RANGE = Pattern.compile("bytes=(\\d*)-(\\d*)");

    private final MediaService mediaService;
    private final StorageService storage;
    private final CurrentUser currentUser;
    private final MediaAccessService mediaAccess;

    public MediaFileResource(MediaService mediaService, StorageService storage, CurrentUser currentUser,
                             MediaAccessService mediaAccess) {
        this.mediaService = mediaService;
        this.storage = storage;
        this.currentUser = currentUser;
        this.mediaAccess = mediaAccess;
    }

    @POST
    @RolesAllowed({"FORMATEUR", "ADMIN"})
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @Produces(MediaType.APPLICATION_JSON)
    public Response upload(@FormDataParam("file") InputStream data, @FormDataParam("file") FormDataBodyPart part) {
        if (data == null || part == null) {
            throw ApiException.badRequest("Missing multipart field 'file'");
        }
        String fileName = part.getContentDisposition().getFileName();
        String contentType = part.getMediaType().getType() + "/" + part.getMediaType().getSubtype();
        MediaFileDto dto = mediaService.upload(currentUser.id(), fileName, contentType, data);
        return Response.status(Response.Status.CREATED).entity(dto).build();
    }

    @GET
    @Path("/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public MediaFileDto metadata(@PathParam("id") Long id) {
        return MediaFileDto.from(mediaAccess.readable(id, currentUser.get()));
    }

    /**
     * Streams the file. Browsers request videos with "Range: bytes=start-end" to seek;
     * we answer 206 Partial Content with only that slice, read directly from MinIO.
     */
    @GET
    @Path("/{id}/content")
    public Response content(@PathParam("id") Long id, @HeaderParam("Range") String rangeHeader) {
        MediaFile file = mediaAccess.readable(id, currentUser.optional().orElse(null));
        long size = file.getSize();
        String disposition = (file.getContentType().startsWith("video/") ? "inline" : "attachment")
                + "; filename*=UTF-8''" + URLEncoder.encode(file.getOriginalName(), StandardCharsets.UTF_8).replace("+", "%20");

        if (rangeHeader == null) {
            StreamingOutput body = out -> {
                try (InputStream in = storage.download(file.getObjectKey())) {
                    in.transferTo(out);
                }
            };
            return Response.ok(body, file.getContentType())
                    .header("Accept-Ranges", "bytes")
                    .header("Content-Length", size)
                    .header("Content-Disposition", disposition)
                    .build();
        }

        Matcher m = RANGE.matcher(rangeHeader.trim());
        if (!m.matches() || (m.group(1).isEmpty() && m.group(2).isEmpty())) {
            return rangeNotSatisfiable(size);
        }
        long start;
        long end;
        if (m.group(1).isEmpty()) {            // "bytes=-500": last 500 bytes
            long suffix = Long.parseLong(m.group(2));
            start = Math.max(0, size - suffix);
            end = size - 1;
        } else {
            start = Long.parseLong(m.group(1));
            end = m.group(2).isEmpty() ? size - 1 : Math.min(Long.parseLong(m.group(2)), size - 1);
        }
        if (start >= size || start > end) {
            return rangeNotSatisfiable(size);
        }

        long length = end - start + 1;
        long from = start;
        StreamingOutput body = out -> {
            try (InputStream in = storage.download(file.getObjectKey(), from, length)) {
                in.transferTo(out);
            }
        };
        return Response.status(Response.Status.PARTIAL_CONTENT)
                .entity(body)
                .type(file.getContentType())
                .header("Accept-Ranges", "bytes")
                .header("Content-Range", "bytes " + start + "-" + end + "/" + size)
                .header("Content-Length", length)
                .header("Content-Disposition", disposition)
                .build();
    }

    private Response rangeNotSatisfiable(long size) {
        return Response.status(Response.Status.REQUESTED_RANGE_NOT_SATISFIABLE)
                .header("Content-Range", "bytes */" + size)
                .build();
    }
}
