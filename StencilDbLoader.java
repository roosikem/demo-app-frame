package com.demo.ejb.faceframe;

import com.demo.ejb.faceframe.entity.FaceFrameSetting;
import com.demo.ejb.faceframe.entity.FaceFrameStencil;
import com.demo.ejb.faceframe.repository.FaceFrameSettingRepository;
import com.demo.ejb.faceframe.repository.FaceFrameStencilRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.json.JsonObject;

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
public class StencilDbLoader {

    static final String STICKER_FOLDER = "stickers/";
    static final int MAX_STENCILS = 200;
    static final int MAX_STICKERS = 100;
    static final int MAX_FILE_BYTES = 1024 * 1024;
    static final long MAX_TOTAL_BYTES = 50L * 1024 * 1024;

    private static final Logger LOG = Logger.getLogger(StencilDbLoader.class.getName());

    private static final String STENCIL = "stencil";
    private static final String STICKER = "sticker";

    private final FaceFrameStencilRepository stencilRepository;
    private final FaceFrameSettingRepository settingRepository;

    @Inject
    public StencilDbLoader(FaceFrameStencilRepository stencilRepository,
                           FaceFrameSettingRepository settingRepository) {
        this.stencilRepository = stencilRepository;
        this.settingRepository = settingRepository;
    }

    /** Required by CDI for the client proxy of an application scoped bean; not for direct use. */
    protected StencilDbLoader() {
        this(null, null);
    }

    /**
     * @param previousSettings used again when the settings cannot be read from the database; may be {@code null}
     */
    public StencilData load(StencilJson previousSettings) {
        Map<String, StencilFile> images = new HashMap<>();
        List<JsonObject> stencils = new ArrayList<>();
        List<JsonObject> stickers = new ArrayList<>();
        long totalBytes = 0;

        for (FaceFrameStencil row : stencilRepository.findActive()) {
            try {
                boolean sticker = isSticker(row);
                List<JsonObject> list = sticker ? stickers : stencils;
                requireRoom(list.size(), sticker ? MAX_STICKERS : MAX_STENCILS, sticker ? "stickers" : "stencils");
                String path = (sticker ? STICKER_FOLDER : "") + row.getId() + ".png";
                JsonObject entry = sticker
                        ? StencilManifest.sticker(row, path)
                        : StencilManifest.stencil(row, path);
                byte[] data = row.getImage();
                checkImage(path, data, sticker, totalBytes);
                totalBytes += data.length;
                images.put(path, StencilFile.of(data, StencilImage.CONTENT_TYPE));
                list.add(entry);
            } catch (StencilException e) {
                LOG.warning(() -> "face_frame_stencil, id " + StencilException.printable(row.getId()) + " left out: "
                        + e.getMessage());
            }
        }
        StencilJson list = StencilJson.of(StencilManifest.list(stencils, stickers));
        StencilJson settings = loadSettings(previousSettings);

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
            throw new StencilException("more than " + max + " " + what);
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
     * Settings only change how the editor behaves: a database error or broken settings must not cost the stencils.
     *
     * @return the previous settings after a database error; {@code null} if there are none or they cannot be used
     */
    private StencilJson loadSettings(StencilJson previous) {
        List<FaceFrameSetting> rows;
        try {
            rows = settingRepository.findAll();
        } catch (RuntimeException e) {
            LOG.warning(() -> "Settings not loaded from the database, "
                    + (previous != null ? "the previous ones stay" : "the editor uses its own") + ": "
                    + StencilException.rootMessage(e));
            LOG.log(Level.FINE, "Settings load failure", e);
            return previous;
        }
        if (rows.isEmpty()) {
            return null;
        }
        try {
            return StencilJson.of(StencilSettings.check(rows));
        } catch (StencilException e) {
            LOG.warning(() -> e.getMessage() + "; the editor uses its own settings");
            return null;
        } catch (RuntimeException e) {
            // not expected after the checks; the stencils are still served
            LOG.warning(() -> StencilSettings.FILE_NAME + " cannot be used ("
                    + StencilException.rootMessage(e) + "); the editor uses its own settings");
            LOG.log(Level.FINE, "Settings failure", e);
            return null;
        }
    }
}
