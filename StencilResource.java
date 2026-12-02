package com.demo.rest;

import com.demo.ejb.faceframe.StencilCache;
import com.demo.ejb.faceframe.StencilFile;
import com.demo.ejb.faceframe.StencilJson;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.CacheControl;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.EntityTag;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Request;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;

/**
 * Serves the FaceFrame stencils from {@link StencilCache}: {@code GET /api/face-frame/stencils/stencils.json},
 * {@code .../face-frame-settings.json} (when there are settings) and {@code GET /api/face-frame/stencils/{file}}.
 * The app runs behind a login, so every answer is {@code private}: only the user's browser may cache it, never a
 * shared proxy or CDN.
 */
@Path("/face-frame/stencils")
@RequestScoped
public class StencilResource {

    private static final int IMAGE_MAX_AGE_SECONDS = 24 * 60 * 60;
    private static final String NOSNIFF_HEADER = "X-Content-Type-Options";
    private static final String NOSNIFF = "nosniff";

    private final StencilCache cache;

    @Inject
    public StencilResource(StencilCache cache) {
        this.cache = cache;
    }

    /**
     * Not for direct use. Public because RESTEasy requires a public constructor when it registers the resource;
     * CDI then creates it with the {@link Inject} constructor (and uses this one for its proxy).
     */
    public StencilResource() {
        this(null);
    }

    @GET
    @Path("stencils.json")
    public Response getStencils(@Context Request request) {
        return cache.getStencils().map(json -> respond(json, request)).orElseGet(StencilResource::notFound);
    }

    @GET
    @Path("face-frame-settings.json")
    public Response getSettings(@Context Request request) {
        return cache.getSettings().map(json -> respond(json, request)).orElseGet(StencilResource::notFound);
    }

    @GET
    @Path("{path: .+}")
    public Response getImage(@PathParam("path") String path, @Context Request request) {
        return cache.getImage(path).map(image -> respond(image, request)).orElseGet(StencilResource::notFound);
    }

    /** Revalidated on every load, so new stencils and settings appear. */
    private static Response respond(StencilJson json, Request request) {
        EntityTag etag = new EntityTag(json.etag());
        Response.ResponseBuilder response = request.evaluatePreconditions(etag);
        if (response == null) {
            response = Response.ok(json.content(), MediaType.APPLICATION_JSON_TYPE).tag(etag);
        }
        return response.cacheControl(revalidated()).header(NOSNIFF_HEADER, NOSNIFF).build();
    }

    /** Images are cached for a day. */
    private static Response respond(StencilFile image, Request request) {
        EntityTag etag = new EntityTag(image.etag());
        Response.ResponseBuilder response = request.evaluatePreconditions(etag);
        if (response == null) {
            response = Response.ok((StreamingOutput) image::writeTo, image.contentType())
                    .header(HttpHeaders.CONTENT_LENGTH, image.size())
                    .tag(etag);
        }
        return response.cacheControl(cachedForADay()).header(NOSNIFF_HEADER, NOSNIFF).build();
    }

    private static Response notFound() {
        return Response.status(Response.Status.NOT_FOUND)
                .cacheControl(revalidated())
                .header(NOSNIFF_HEADER, NOSNIFF)
                .build();
    }

    private static CacheControl cachedForADay() {
        CacheControl cacheControl = new CacheControl();
        cacheControl.setPrivate(true);
        cacheControl.setMaxAge(IMAGE_MAX_AGE_SECONDS);
        return cacheControl;
    }

    private static CacheControl revalidated() {
        CacheControl cacheControl = new CacheControl();
        cacheControl.setPrivate(true);
        cacheControl.setNoCache(true);
        return cacheControl;
    }
}
