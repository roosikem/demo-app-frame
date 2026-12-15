package com.demo.rest;

import com.demo.ejb.faceframe.cache.StencilCache;
import com.demo.ejb.faceframe.record.StencilFile;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.CacheControl;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.EntityTag;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Request;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;

/**
 * Serves the FaceFrame stencils from {@link StencilCache}: {@code GET /api/face-frame/stencils/stencils.json},
 * {@code .../face-frame-settings.json} ({@code {}} when there are none) and
 * {@code GET /api/face-frame/stencils/image/{id}.png}.
 * The app runs behind a login, so every answer is {@code private}: only the user's browser may cache it, never a
 * shared proxy or CDN.
 */
@Path("/face-frame/stencils")
@RequestScoped
public class StencilResource {

    private static final int IMAGE_MAX_AGE_SECONDS = 24 * 60 * 60;
    private static final String NOSNIFF_HEADER = "X-Content-Type-Options";
    private static final String NOSNIFF = "nosniff";
    /** settings are optional: none, invalid, too large or not loaded yet give {} and the editor uses its own */
    private static final StencilFile NO_SETTINGS = StencilFile.json("{}");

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
        return cache.getStencils().map(json -> respond(json, request, revalidated())).orElseGet(StencilResource::notFound);
    }

    @GET
    @Path("face-frame-settings.json")
    public Response getSettings(@Context Request request) {
        return respond(cache.getSettings().orElse(NO_SETTINGS), request, revalidated());
    }

    /** Only image/12.png (stencil or sticker, id digits only); JAX-RS answers 404 for every other path. */
    @GET
    @Path("image/{id: [1-9][0-9]{0,18}}.png")
    public Response getImage(@PathParam("id") String id, @Context Request request) {
        return cache.getImage(id).map(image -> respond(image, request, cachedForADay()))
                .orElseGet(StencilResource::notFound);
    }

    /**
     * The file as stored, with its entity tag. The two JSON files are revalidated on every load, so new stencils and
     * settings appear; images are cached for a day.
     */
    private static Response respond(StencilFile file, Request request, CacheControl cacheControl) {
        EntityTag etag = new EntityTag(file.etag());
        Response.ResponseBuilder response = request.evaluatePreconditions(etag);
        if (response == null) {
            response = Response.ok((StreamingOutput) file::writeTo, file.contentType())
                    .header(HttpHeaders.CONTENT_LENGTH, file.size())
                    .tag(etag);
        }
        return response.cacheControl(cacheControl).header(NOSNIFF_HEADER, NOSNIFF).build();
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
