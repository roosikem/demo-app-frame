package com.demo.ejb.faceframe;

import com.demo.ejb.faceframe.entity.FaceFrameSetting;
import com.demo.ejb.faceframe.entity.FaceFrameStencil;
import com.demo.ejb.faceframe.repository.FaceFrameSettingRepository;
import com.demo.ejb.faceframe.repository.FaceFrameStencilRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Builds the files for the browser from the tables face_frame_stencil and face_frame_setting: the images,
 * {@code stencils.json} and {@code face-frame-settings.json}. A row that breaks a rule is left out and logged, the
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
     * @return the images, {@code stencils.json} and, if there are settings, {@code face-frame-settings.json}, keyed
     *         by path
     */
    public Map<String, StencilFile> load() throws StencilException {
        Map<String, StencilFile> files = new HashMap<>();
        List<Map<String, Object>> stencils = new ArrayList<>();
        List<Map<String, Object>> stickers = new ArrayList<>();
        long totalBytes = 0;

        for (FaceFrameStencil row : stencilRepository.findActive()) {
            try {
                boolean sticker = isSticker(row);
                List<Map<String, Object>> list = sticker ? stickers : stencils;
                requireRoom(list.size(), sticker ? MAX_STICKERS : MAX_STENCILS, sticker ? "stickers" : "stencils");
                String path = (sticker ? STICKER_FOLDER : "") + row.getId() + ".png";
                Map<String, Object> entry = sticker
                        ? StencilManifest.sticker(row, path)
                        : StencilManifest.stencil(row, path);
                byte[] data = row.getImage();
                checkImage(path, data, sticker, totalBytes);
                totalBytes += data.length;
                files.put(path, StencilFile.of(data, StencilImage.CONTENT_TYPE));
                list.add(entry);
            } catch (StencilException e) {
                LOG.warning(() -> "face_frame_stencil, id " + StencilException.printable(row.getId()) + " left out: "
                        + e.getMessage());
            }
        }
        files.put(StencilManifest.FILE_NAME,
                StencilFile.of(StencilManifest.toJson(stencils, stickers), StencilManifest.CONTENT_TYPE));
        addSettings(files, settingRepository.findAll());

        String size = String.format(Locale.ROOT, "%.1f MB", totalBytes / (1024.0 * 1024.0));
        LOG.info(() -> "Loaded " + stencils.size() + " stencils, " + stickers.size() + " stickers"
                + (files.containsKey(StencilSettings.FILE_NAME) ? " and editor settings" : "") + " (" + size
                + ") from the database");
        return files;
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

    /** Settings only change how the editor behaves: broken ones must not cost the stencils. */
    private static void addSettings(Map<String, StencilFile> files, List<FaceFrameSetting> settings) {
        if (settings.isEmpty()) {
            return;
        }
        try {
            StencilSettings.Checked checked = StencilSettings.check(settings);
            if (!checked.dropped().isEmpty()) {
                LOG.warning(() -> "face_frame_setting: unknown or wrong type, left out: "
                        + String.join(", ", checked.dropped()));
            }
            files.put(StencilSettings.FILE_NAME, StencilFile.of(checked.json(), StencilSettings.CONTENT_TYPE));
        } catch (StencilException e) {
            LOG.warning(() -> e.getMessage() + "; the editor uses its own settings");
        }
    }
}
