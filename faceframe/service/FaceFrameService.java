package com.demo.ejb.faceframe.service;

import com.demo.ejb.faceframe.entity.FaceFrameStencil;
import com.demo.ejb.faceframe.exception.StencilException;
import com.demo.ejb.faceframe.record.StencilData;
import com.demo.ejb.faceframe.record.StencilEntry;
import com.demo.ejb.faceframe.record.StencilFile;
import com.demo.ejb.faceframe.record.StencilList;
import com.demo.ejb.faceframe.record.StickerEntry;
import com.demo.ejb.faceframe.repository.FaceFrameSettingRepository;
import com.demo.ejb.faceframe.repository.FaceFrameStencilRepository;
import com.demo.ejb.faceframe.validator.StencilImage;
import com.demo.ejb.faceframe.validator.StencilSettings;
import com.demo.ejb.faceframe.validator.StencilValidator;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.json.bind.Jsonb;
import jakarta.json.bind.JsonbBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Builds the data for the browser from the tables face_frame_stencil and face_frame_setting: the images, the
 * stencil list and the settings. A row that breaks a rule is left out and logged, the
 * others are still served.
 */
@ApplicationScoped
public class FaceFrameService {

    /** Stencils and stickers share the id space (one primary key), so all images are in one folder. */
    private static final String IMAGE_FOLDER = "image/";
    static final int MAX_STENCILS = 200;
    static final int MAX_STICKERS = 100;
    static final int MAX_FILE_BYTES = 1024 * 1024;
    static final long MAX_TOTAL_BYTES = 50L * 1024 * 1024;

    private static final Logger LOG = Logger.getLogger(FaceFrameService.class.getName());
    /** Thread safe; writes the records of stencils.json as JSON (compact, null fields left out). */
    private static final Jsonb JSONB = JsonbBuilder.create();

    private static final String STENCIL = "stencil";
    private static final String STICKER = "sticker";

    private final FaceFrameStencilRepository stencilRepository;
    private final FaceFrameSettingRepository settingRepository;

    @Inject
    public FaceFrameService(FaceFrameStencilRepository stencilRepository,
                           FaceFrameSettingRepository settingRepository) {
        this.stencilRepository = stencilRepository;
        this.settingRepository = settingRepository;
    }

    /** Required by CDI for the client proxy of an application scoped bean; not for direct use. */
    protected FaceFrameService() {
        this(null, null);
    }

    /**
     * @param previousSettings used again when the settings cannot be read from the database; may be {@code null}
     */
    public StencilData load(StencilFile previousSettings) {
        Map<String, StencilFile> images = new HashMap<>();
        List<StencilEntry> stencils = new ArrayList<>();
        List<StickerEntry> stickers = new ArrayList<>();
        long totalBytes = 0;

        // one row more than the limit, so "more than 200 stencils" is logged; rows after that are not read
        List<FaceFrameStencil> rows = new ArrayList<>(stencilRepository.findActive(STENCIL, MAX_STENCILS + 1));
        rows.addAll(stencilRepository.findActive(STICKER, MAX_STICKERS + 1));
        for (FaceFrameStencil row : rows) {
            try {
                boolean sticker = isSticker(row);
                int count = sticker ? stickers.size() : stencils.size();
                requireRoom(count, sticker ? MAX_STICKERS : MAX_STENCILS, sticker ? "stickers" : "stencils");
                String id = StencilValidator.id(row);
                String path = IMAGE_FOLDER + id + ".png";
                // texts first, then the image (as before): a row is left out at its first problem
                StickerEntry stickerEntry = sticker ? new StickerEntry(id, path, StencilValidator.label(row)) : null;
                StencilEntry stencilEntry = sticker ? null : new StencilEntry(id, path, StencilValidator.label(row),
                        StencilValidator.category(row), StencilValidator.tags(row));
                byte[] data = row.getImage();
                checkImage(path, data, sticker, totalBytes);
                totalBytes += data.length;
                images.put(id, StencilFile.of(data, StencilImage.CONTENT_TYPE));
                if (sticker) {
                    stickers.add(stickerEntry);
                } else {
                    stencils.add(stencilEntry);
                }
            } catch (StencilException e) {
                LOG.warning(() -> "face_frame_stencil, id " + row.getId() + " left out: "
                        + e.getMessage());
            }
        }
        StencilFile list = StencilFile.json(JSONB.toJson(
                new StencilList(StencilList.VERSION, stencils, stickers.isEmpty() ? null : stickers)));
        StencilFile settings = loadSettings(previousSettings);

        String size = String.format(Locale.ROOT, "%.1f MB", totalBytes / (1024.0 * 1024.0));
        LOG.info(() -> "Loaded " + stencils.size() + " stencils, " + stickers.size() + " stickers"
                + (settings != null ? " and editor settings" : "") + " (" + size
                + ") from the database");
        return new StencilData(list, settings, images);
    }

    private static boolean isSticker(FaceFrameStencil row) throws StencilException {
        if (!STENCIL.equals(row.getKind()) && !STICKER.equals(row.getKind())) {
            throw new StencilException("kind must be " + STENCIL + " or " + STICKER);
        }
        return STICKER.equals(row.getKind());
    }

    private static void requireRoom(int count, int max, String what) throws StencilException {
        if (count >= max) {
            throw new StencilException("more than " + max + " " + what + "; the rows after this one are not read");
        }
    }

    private static void checkImage(String path, byte[] data, boolean sticker, long totalBytes)
            throws StencilException {
        if (data == null) {
            throw new StencilException(path + ": no image");
        }
        if (data.length > MAX_FILE_BYTES) {
            throw new StencilException(path + ": larger than 1 MB");
        }
        if (totalBytes + data.length > MAX_TOTAL_BYTES) {
            throw new StencilException("all images together are larger than 50 MB");
        }
        if (sticker) {
            StencilImage.validateSticker(path, data);
        } else {
            StencilImage.validate(path, data);
        }
    }

    /**
     * Settings only change how the editor behaves: a database error or too large settings must not cost the stencils.
     *
     * @return the previous settings after a database error; {@code null} if there are none or they are too large
     */
    private StencilFile loadSettings(StencilFile previous) {
        String json;
        try {
            json = settingRepository.findAllAsJson();
        } catch (RuntimeException e) {
            LOG.warning(() -> "Settings not loaded from the database, "
                    + (previous != null ? "the previous ones stay" : "the editor uses its own") + ": "
                    + StencilException.rootMessage(e));
            LOG.log(Level.FINE, "Settings load failure", e);
            return previous;
        }
        if (json == null) {
            return null;
        }
        try {
            return StencilFile.json(StencilSettings.check(json));
        } catch (StencilException e) {
            LOG.warning(() -> e.getMessage() + "; the editor uses its own settings");
            return null;
        }
    }
}
