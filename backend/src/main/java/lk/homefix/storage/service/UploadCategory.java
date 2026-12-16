package lk.homefix.storage.service;

/**
 * Intended use of an uploaded object, which determines its accepted media types.
 */
public enum UploadCategory {
    /**
     * Repair and progress photos, restricted to supported image formats.
     */
    IMAGE,

    /**
     * Technician verification documents, which may be images or PDF files.
     */
    DOCUMENT
}
